package cl.iei093.mqttdemo

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

/**
 * End-to-end check of the MQTT flow behind the screen: connect to a public
 * broker, subscribe to a unique topic, publish to it and receive the message.
 *
 * It needs Internet access, so it is skipped (JUnit assumption) when the public
 * broker cannot be reached instead of failing the whole suite.
 */
class MqttManagerIntegrationTest {

    private val brokerUri = "tcp://test.mosquitto.org:1883"

    @Test(timeout = 45_000)
    fun publishesAndReceivesThroughPublicBroker() {
        assumeTrue("broker público no alcanzable desde este equipo", brokerIsReachable())

        val topic = "iei093/mqttdemo/" + UUID.randomUUID().toString()
        val payload = "hola desde el test"
        val connected = CountDownLatch(1)
        val received = CountDownLatch(1)
        val receivedPayload = AtomicReference<String>()
        val receivedTopic = AtomicReference<String>()
        val failure = AtomicReference<Throwable>()

        val managerRef = AtomicReference<MqttManager>()

        val manager = MqttManager(object : MqttManager.Listener {
            override fun onConnected(uri: String) {
                connected.countDown()
            }

            override fun onReconnected(uri: String) = Unit

            override fun onConnectionLost(reason: String) = Unit

            override fun onSubscribed(filter: String, qos: Int) {
                managerRef.get().publish(topic, payload, 1)
            }

            override fun onMessageReceived(topic: String, payload: String, qos: Int) {
                receivedTopic.set(topic)
                receivedPayload.set(payload)
                received.countDown()
            }

            override fun onMessagePublished(topic: String, payload: String, qos: Int) = Unit

            override fun onDisconnected() = Unit

            override fun onFailure(operation: String, error: Throwable?) {
                failure.compareAndSet(null, error ?: IllegalStateException(operation))
                connected.countDown()
                received.countDown()
            }
        })

        managerRef.set(manager)

        try {
            manager.connect(brokerUri, "iei093-test-" + UUID.randomUUID())

            assertTrue("no se conectó al broker", connected.await(20, TimeUnit.SECONDS))
            failure.get()?.let { throw AssertionError("falló la operación MQTT: ${it.message}", it) }

            manager.subscribe(topic, 1)

            assertTrue("no llegó el mensaje publicado", received.await(20, TimeUnit.SECONDS))
            failure.get()?.let { throw AssertionError("falló la operación MQTT: ${it.message}", it) }
            assertEquals(topic, receivedTopic.get())
            assertEquals(payload, receivedPayload.get())
        } finally {
            manager.close()
        }
    }

    private fun brokerIsReachable(): Boolean {
        val host = "test.mosquitto.org"
        val port = 1883
        return try {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), 5_000)
                true
            }
        } catch (e: Exception) {
            false
        }
    }
}
