# MQTT Demo — Actividad 3.3 (IEI-093, Programación Android)

App Android que integra el protocolo **MQTT** para comunicar dispositivos en tiempo real:
se conecta a un broker, se suscribe a un topic, publica mensajes y muestra lo que recibe.

## Cómo cumple la pauta

| Exigencia de la pauta | Dónde está |
| --- | --- |
| Indagar arquitectura, protocolos y librerías MQTT | sección *Marco conceptual* de este README |
| El producto en un repositorio Git | https://github.com/samueleduardobuguenovega-lang/iei093-mqtt-demo |
| Dependencias MQTT en `build.gradle` del módulo app | `app/build.gradle.kts` → `org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5` |
| Permisos de Internet en `AndroidManifest.xml` | `app/src/main/AndroidManifest.xml` |
| Configurar la conexión en la actividad principal | `MainActivity.connectToBroker()` → `MqttManager.connect()` con `MqttClient.generateClientId()`, `tcp://test.mosquitto.org:1883` y `cleanSession = true` |
| Suscribirse a `test/topic` | `MainActivity.subscribeToTopic()` → `mqtt.subscribe("test/topic", 0)` |
| Observar los mensajes en los logs | `MqttManager` escribe en Logcat con el tag `MQTT` |
| Publicar desde MQTT Explorer u otro cliente MQTT | `tools/MqttPublisher.java` (o MQTT Explorer) |
| Conexión exitosa (criterio 1) | Estado en pantalla + Logcat + `MqttManagerIntegrationTest` |
| Suscripción y recepción (criterio 2) | Registro en pantalla + Logcat + `MqttManagerIntegrationTest` |

## Marco conceptual (arquitectura, protocolo y librerías)

**Arquitectura.** MQTT es un protocolo M2M de tipo *publicación/suscripción* sobre TCP. Los
dispositivos no se hablan entre sí: se conectan a un **broker** (servidor central) que recibe
los mensajes de los **publisher** y los reparte a los **suscriptores** del topic. La topología
resulta en estrella, con el broker al centro.

**Protocolo.** Cada mensaje va a un **topic**: una jerarquía separada por `/`
(`iei093/sala/temperatura`). En la suscripción se pueden usar comodines: `+` reemplaza un nivel
y `#` el resto de la jerarquía (solo al final). El **QoS** define la garantía de entrega:
QoS 0 “al menos una vez sin confirmación”, QoS 1 “al menos una vez con confirmación” y
QoS 2 “exactamente una vez”. Puertos habituales: `1883` sin cifrar y `8883` con TLS.

**Librerías.** Este proyecto usa **Eclipse Paho** (`org.eclipse.paho.client.mqttv3`), referencia
en Java/Kotlin. Alternativas equivalentes: HiveMQ MQTT Client (Java, MQTT 5.0), MQTT.js
(JavaScript) y paho-mqtt (Python). Del lado servidor, Mosquitto es el broker libre más común
—el que se usa aquí es la instancia pública `test.mosquitto.org`—.

## Estructura

```
app/src/main/java/cl/iei093/mqttdemo/
├── MainActivity.kt        Pantalla: conectar, suscribir, publicar, registro de eventos
├── MqttManager.kt         Envoltorio del cliente Paho (connect/subscribe/publish/disconnect)
└── MqttTopicRules.kt      Validación de topics y filtros según MQTT 3.1.1 (§4.7)
app/src/test/java/cl/iei093/mqttdemo/
├── MqttTopicRulesTest.kt          8 tests unitarios (JVM, sin emulador)
└── MqttManagerIntegrationTest.kt  Test real contra test.mosquitto.org
```

## Abrir el proyecto

1. Android Studio → **Open** → `C:\Users\Neko\AndroidStudioProjects\MqttDemo`.
2. Esperar la sincronización de Gradle (la primera vez descarga Paho).
3. Ejecutar en un emulador o dispositivo físico (Android 7.0 / API 24 o superior).

Sin Android Studio, por consola:

```bash
./gradlew :app:assembleDebug          # APK en app/build/outputs/apk/debug/
./gradlew :app:testDebugUnitTest      # tests unitarios + integración MQTT
```

## Uso de la app

![Captura de la app conectada al broker](docs/captura-emulador.png)

1. **Broker**: viene `tcp://test.mosquitto.org:1883`. Puedes usar cualquier broker propio.
2. **Conectar** → el estado pasa a "Conectado a tcp://test.mosquitto.org:1883".
3. **Topic de suscripción**: viene `test/topic`. Botón **Suscribirse**.
4. **Publicar** envía el mensaje al mismo topic con QoS 1: verás la línea `Recibido en test/topic (QoS 0): …`
   (la suscripción es QoS 0, como en la pauta, así que el broker entrega a ese nivel).
5. Para probar con *otro* dispositivo, publica desde fuera y observa el registro de la app.

### Ver los mensajes en Logcat

La pauta pide observar los logs. La app escribe en Logcat con el tag `MQTT`:

```bash
adb logcat -s MQTT:D          # Windows: la salida se filtra con  adb logcat | findstr MQTT
```

Ahí aparece cada mensaje recibido: `Message on test/topic (QoS 0): hola …`.

### Publicar desde fuera (prueba de la pauta)

Con **MQTT Explorer** (Windows/macOS/Linux):

- Host: `test.mosquitto.org`, puerto `1883`, sin usuario ni contraseña.
- Topic: `test/topic`, payload: cualquier texto → **Publish**.

Con el publicador incluido en el repo (Java, usa el mismo Paho):

```bash
java -cp "<ruta-a>/org.eclipse.paho.client.mqttv3-1.2.5.jar" tools/MqttPublisher.java test/topic "hola desde fuera"
```

Con la utilidad de línea de comandos de Mosquitto, si está instalada:

```bash
mosquitto_pub -h test.mosquitto.org -t test/topic -m "hola desde fuera"
```

La app debe mostrar `Recibido en test/topic (QoS 0): hola desde fuera` en pantalla y en Logcat.

## Decisiones técnicas (por qué no se usó `MqttAndroidClient`)

La pauta muestra el snippet de `MqttAndroidClient`, que vive en
`org.eclipse.paho:org.eclipse.paho.android.service`. Ese artefacto **fue archivado por Eclipse**
y obliga a agregar el repositorio de Eclipse, declarar `MqttService` en el manifest y arrastra
dependencias obsoletas (`localbroadcastmanager`) que rompen con Android Gradle Plugin recientes.

Este proyecto usa `MqttAsyncClient`, el cliente Java puro de la misma librería Paho: habla el
mismo protocolo, corre sus propias hebras (la UI nunca se bloquea) y se resuelve desde Maven
Central con una sola dependencia. Lo que pide la pauta —conectar, suscribir, recibir— se cumple igual.

Nota: **no** hace falta `android:usesCleartextTraffic="true"`. Esa bandera solo afecta tráfico
HTTP; MQTT sobre `tcp://` usa un socket propio. Para cifrar, usa `ssl://test.mosquitto.org:8883`.

## Desviaciones respecto de la pauta

1. **Cliente Paho.** La pauta muestra `MqttAndroidClient`, que vive en el artefacto
   `org.eclipse.paho.android.service`; ver el apartado anterior. Se usa `MqttAsyncClient` de la
   misma librería. Todo lo demás se mantiene igual: misma URI, `MqttClient.generateClientId()`,
   `cleanSession = true` y `subscribe("test/topic", 0)`.
2. **QoS de publicación.** La pauta no muestra la publicación (la hace desde MQTT Explorer).
   Aquí se publica con QoS 1 para que el broker confirme la entrega; la suscripción queda en
   QoS 0 como en la pauta, por lo que el mensaje se recibe con QoS 0.
