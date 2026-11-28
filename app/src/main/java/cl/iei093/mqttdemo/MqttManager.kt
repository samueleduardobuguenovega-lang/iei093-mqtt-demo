package cl.iei093.mqttdemo

import android.util.Log
import org.eclipse.paho.client.mqttv3.IMqttActionListener
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.IMqttToken
import org.eclipse.paho.client.mqttv3.MqttAsyncClient
import org.eclipse.paho.client.mqttv3.MqttCallbackExtended
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttException
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

/**
 * Thin wrapper around the Eclipse Paho asynchronous client.
 *
 * Why [MqttAsyncClient] and not `MqttAndroidClient`: the Android Service
 * artifact that provides it was archived by Eclipse and needs an extra Maven
 * repository plus a manifest service declaration. The plain Java client speaks
 * the same protocol and runs on its own threads, so the UI never blocks.
 */
class MqttManager(private val listener: Listener) {

    interface Listener {
        fun onConnected(uri: String)
        fun onReconnected(uri: String)
        fun onConnectionLost(reason: String)
        fun onSubscribed(filter: String, qos: Int)
        fun onMessageReceived(topic: String, payload: String, qos: Int)
        fun onMessagePublished(topic: String, payload: String, qos: Int)
        fun onDisconnected()
        fun onFailure(operation: String, error: Throwable?)
    }

    private var client: MqttAsyncClient? = null

    val isConnected: Boolean
        get() = client?.isConnected == true

    fun connect(uri: String, clientId: String) {
        if (isConnected) return
        close()
        Log.i(TAG, "Connecting to $uri (clientId=$clientId)")

        try {
            val newClient = MqttAsyncClient(uri, clientId, MemoryPersistence())
            newClient.setCallback(buildCallback(uri))
            client = newClient

            val options = MqttConnectOptions().apply {
                isCleanSession = true
                isAutomaticReconnect = true
                connectionTimeout = 10
                keepAliveInterval = 30
            }

            newClient.connect(options, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    // Connection details arrive through connectComplete().
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    listener.onFailure("conectar", exception)
                }
            })
        } catch (e: MqttException) {
            client = null
            listener.onFailure("conectar", e)
        }
    }

    fun subscribe(filter: String, qos: Int) {
        val current = client
        if (current == null || !current.isConnected) {
            listener.onFailure("suscribirse", IllegalStateException("cliente no conectado"))
            return
        }
        try {
            Log.d(TAG, "Subscribing to $filter (QoS $qos)")
            current.subscribe(filter, qos, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    Log.d(TAG, "Subscribed to $filter (QoS $qos)")
                    listener.onSubscribed(filter, qos)
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    listener.onFailure("suscribirse", exception)
                }
            })
        } catch (e: MqttException) {
            listener.onFailure("suscribirse", e)
        }
    }

    fun publish(topic: String, payload: String, qos: Int) {
        val current = client
        if (current == null || !current.isConnected) {
            listener.onFailure("publicar", IllegalStateException("cliente no conectado"))
            return
        }
        try {
            Log.d(TAG, "Publishing to $topic (QoS $qos): $payload")
            val message = MqttMessage(payload.toByteArray(Charsets.UTF_8)).apply {
                this.qos = qos
                isRetained = false
            }
            current.publish(topic, message, null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    Log.d(TAG, "Published to $topic (QoS $qos)")
                    listener.onMessagePublished(topic, payload, qos)
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    listener.onFailure("publicar", exception)
                }
            })
        } catch (e: MqttException) {
            listener.onFailure("publicar", e)
        }
    }

    fun disconnect() {
        val current = client
        if (current == null) {
            listener.onDisconnected()
            return
        }
        try {
            if (!current.isConnected) {
                close()
                listener.onDisconnected()
                return
            }
            current.disconnect(null, object : IMqttActionListener {
                override fun onSuccess(asyncActionToken: IMqttToken?) {
                    close()
                    listener.onDisconnected()
                }

                override fun onFailure(asyncActionToken: IMqttToken?, exception: Throwable?) {
                    close()
                    listener.onDisconnected()
                }
            })
        } catch (e: MqttException) {
            close()
            listener.onFailure("desconectar", e)
        }
    }

    fun close() {
        val current = client ?: return
        client = null
        try {
            current.close()
        } catch (e: MqttException) {
            // Paho refuses to close a client that is still connected.
            Log.w(TAG, "close() falló", e)
        }
    }

    private fun buildCallback(uri: String) = object : MqttCallbackExtended {
        override fun connectComplete(reconnect: Boolean, serverURI: String?) {
            Log.i(TAG, "Connected to $uri (reconnect=$reconnect)")
            if (reconnect) listener.onReconnected(uri) else listener.onConnected(uri)
        }

        override fun connectionLost(cause: Throwable?) {
            val reason = cause?.message ?: "sin detalle"
            Log.w(TAG, "Connection lost: $reason")
            listener.onConnectionLost(reason)
        }

        override fun messageArrived(topic: String?, message: MqttMessage?) {
            if (topic == null || message == null) return
            val payload = String(message.payload, Charsets.UTF_8)
            // The guideline asks to watch the receptor in the logs: this line is
            // what Logcat shows for every inbound message.
            Log.d(TAG, "Message on $topic (QoS ${message.qos}): $payload")
            listener.onMessageReceived(topic, payload, message.qos)
        }

        override fun deliveryComplete(token: IMqttDeliveryToken?) {
            // Delivery acknowledgements are reported by publish()'s listener.
        }
    }

    private companion object {
        const val TAG = "MQTT"
    }
}
