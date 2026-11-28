package cl.iei093.mqttdemo

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import org.eclipse.paho.client.mqttv3.MqttClient
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Single-screen MQTT demo: connect to a broker, subscribe to a topic, publish
 * to it and watch both directions in the on-screen log.
 */
class MainActivity : AppCompatActivity(), MqttManager.Listener {

    private lateinit var mqtt: MqttManager
    private lateinit var brokerInput: EditText
    private lateinit var topicInput: EditText
    private lateinit var messageInput: EditText
    private lateinit var statusText: TextView
    private lateinit var logText: TextView
    private lateinit var logScroll: ScrollView
    private lateinit var connectButton: Button
    private lateinit var disconnectButton: Button
    private lateinit var subscribeButton: Button
    private lateinit var publishButton: Button

    private val timeFormat = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
    private val logLines = ArrayList<String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        mqtt = MqttManager(this)
        bindViews()
        wireActions()
        showConnectionState(connected = false)
    }

    private fun bindViews() {
        brokerInput = findViewById(R.id.brokerInput)
        topicInput = findViewById(R.id.topicInput)
        messageInput = findViewById(R.id.messageInput)
        statusText = findViewById(R.id.statusText)
        logText = findViewById(R.id.logText)
        logScroll = findViewById(R.id.logScroll)
        connectButton = findViewById(R.id.connectButton)
        disconnectButton = findViewById(R.id.disconnectButton)
        subscribeButton = findViewById(R.id.subscribeButton)
        publishButton = findViewById(R.id.publishButton)
    }

    private fun wireActions() {
        connectButton.setOnClickListener { connectToBroker() }
        disconnectButton.setOnClickListener { mqtt.disconnect() }
        subscribeButton.setOnClickListener { subscribeToTopic() }
        publishButton.setOnClickListener { publishMessage() }
        findViewById<Button>(R.id.clearButton).setOnClickListener { clearLog() }
    }

    private fun connectToBroker() {
        val uri = brokerInput.text.toString().trim()
        if (uri.isEmpty()) {
            appendLog(getString(R.string.error_empty_broker))
            return
        }
        statusText.setText(R.string.status_connecting)
        statusText.setTextColor(getColor(R.color.status_connecting))
        appendLog("${getString(R.string.status_connecting)} $uri")
        mqtt.connect(uri, MqttClient.generateClientId())
    }

    private fun subscribeToTopic() {
        val filter = topicInput.text.toString().trim()
        if (!mqtt.isConnected) {
            appendLog(getString(R.string.error_not_connected))
            return
        }
        if (!MqttTopicRules.isValidSubscribeFilter(filter)) {
            appendLog(getString(R.string.error_invalid_filter))
            return
        }
        mqtt.subscribe(filter, SUBSCRIBE_QOS)
    }

    private fun publishMessage() {
        val topic = topicInput.text.toString().trim()
        val payload = messageInput.text.toString()
        if (!mqtt.isConnected) {
            appendLog(getString(R.string.error_not_connected))
            return
        }
        if (!MqttTopicRules.isValidPublishTopic(topic)) {
            appendLog(getString(R.string.error_invalid_topic))
            return
        }
        if (payload.isEmpty()) {
            appendLog(getString(R.string.error_empty_message))
            return
        }
        mqtt.publish(topic, payload, PUBLISH_QOS)
    }

    private fun showConnectionState(connected: Boolean) {
        statusText.setTextColor(
            getColor(if (connected) R.color.status_connected else R.color.status_disconnected)
        )
        // The connected label carries the broker URI, so the caller sets it.
        if (!connected) {
            statusText.setText(R.string.status_disconnected)
        }
        connectButton.isEnabled = !connected
        disconnectButton.isEnabled = connected
        subscribeButton.isEnabled = connected
        publishButton.isEnabled = connected
    }

    private fun clearLog() {
        logLines.clear()
        logText.text = ""
    }

    private fun appendLog(line: String) {
        logLines.add("${timeFormat.format(Date())}  $line")
        while (logLines.size > MAX_LOG_LINES) {
            logLines.removeAt(0)
        }
        logText.text = logLines.joinToString("\n")
        logScroll.post { logScroll.fullScroll(View.FOCUS_DOWN) }
    }

    // ---- MqttManager.Listener: Paho calls back on its own threads ----

    override fun onConnected(uri: String) {
        runOnUiThread {
            statusText.text = getString(R.string.status_connected, uri)
            showConnectionState(connected = true)
            appendLog(getString(R.string.log_connected, uri))
        }
    }

    override fun onReconnected(uri: String) {
        runOnUiThread {
            statusText.text = getString(R.string.status_connected, uri)
            showConnectionState(connected = true)
            appendLog(getString(R.string.log_connected, uri))
        }
    }

    override fun onConnectionLost(reason: String) {
        runOnUiThread {
            statusText.text = getString(R.string.status_connection_lost, reason)
            showConnectionState(connected = false)
            appendLog(getString(R.string.status_connection_lost, reason))
        }
    }

    override fun onSubscribed(filter: String, qos: Int) {
        runOnUiThread { appendLog(getString(R.string.log_subscribed, filter, qos)) }
    }

    override fun onMessageReceived(topic: String, payload: String, qos: Int) {
        runOnUiThread { appendLog(getString(R.string.log_received, topic, qos, payload)) }
    }

    override fun onMessagePublished(topic: String, payload: String, qos: Int) {
        runOnUiThread { appendLog(getString(R.string.log_published, topic, qos, payload)) }
    }

    override fun onDisconnected() {
        runOnUiThread {
            statusText.setText(R.string.status_disconnected)
            showConnectionState(connected = false)
            appendLog(getString(R.string.log_disconnected))
        }
    }

    override fun onFailure(operation: String, error: Throwable?) {
        runOnUiThread {
            appendLog(getString(R.string.log_error, "$operation: ${error?.message ?: "sin detalle"}"))
        }
    }

    override fun onDestroy() {
        mqtt.close()
        super.onDestroy()
    }

    private companion object {
        /**
         * QoS de la suscripcion: 0, igual que en la pauta
         * (`client.subscribe("test/topic", 0)`). El broker rebaja a 0 la
         * entrega aunque el mensaje se publique con QoS 1.
         */
        const val SUBSCRIBE_QOS = 0

        /** QoS de la publicacion: 1 para que el broker confirme la recepcion. */
        const val PUBLISH_QOS = 1
        const val MAX_LOG_LINES = 200
    }
}
