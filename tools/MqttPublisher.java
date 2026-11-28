import org.eclipse.paho.client.mqttv3.MqttClient;
import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.eclipse.paho.client.mqttv3.MqttMessage;
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence;

/**
 * Standalone MQTT publisher, used to reproduce the guideline test where an
 * external client publishes to the topic the Android app is subscribed to.
 *
 * Run it directly (Java 11+ compiles the single source file on the fly):
 *
 *   java -cp &lt;path&gt;/org.eclipse.paho.client.mqttv3-1.2.5.jar \
 *        tools/MqttPublisher.java test/topic "hola desde fuera"
 *
 * Arguments: topic [payload] [brokerUri]
 */
public final class MqttPublisher {

    public static void main(String[] args) throws Exception {
        String topic = args.length > 0 ? args[0] : "test/topic";
        String payload = args.length > 1 ? args[1] : "hola desde un cliente externo";
        String uri = args.length > 2 ? args[2] : "tcp://test.mosquitto.org:1883";

        MqttClient client = new MqttClient(uri, MqttClient.generateClientId(), new MemoryPersistence());
        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);

        client.connect(options);
        System.out.println("connected to " + uri);

        MqttMessage message = new MqttMessage(payload.getBytes("UTF-8"));
        message.setQos(1);
        client.publish(topic, message);
        System.out.println("published on " + topic + ": " + payload);

        client.disconnect();
        client.close();
    }
}
