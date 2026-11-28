# MQTT Demo — Actividad 3.3 (IEI-093, Programación Android)

App Android que integra el protocolo **MQTT** para comunicar dispositivos en tiempo real:
se conecta a un broker, se suscribe a un topic, publica mensajes y muestra lo que recibe.

## Cómo cumple la pauta

| Exigencia de la pauta | Dónde está |
| --- | --- |
| Dependencias MQTT en `app/build.gradle` | `app/build.gradle.kts` → `org.eclipse.paho:org.eclipse.paho.client.mqttv3:1.2.5` |
| Permisos de Internet en el manifest | `app/src/main/AndroidManifest.xml` |
| Configurar la conexión MQTT | `MqttManager.kt` (`connect`, `subscribe`, `publish`) |
| Suscripción a un topic y recepción | `MqttManager.buildCallback` → `messageArrived` |
| Conexión exitosa (criterio 1) | Estado en pantalla + línea de registro + `MqttManagerIntegrationTest` |
| Suscripción y recepción (criterio 2) | Registro en pantalla + `MqttManagerIntegrationTest` |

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
4. **Publicar** envía el mensaje al mismo topic con QoS 1: verás la línea `Recibido en test/topic (QoS 1): …`.
5. Para probar con *otro* dispositivo, publica desde fuera y observa el registro de la app.

### Publicar desde fuera (prueba de la pauta)

Con **MQTT Explorer** (Windows/macOS/Linux):

- Host: `test.mosquitto.org`, puerto `1883`, sin usuario ni contraseña.
- Topic: `test/topic`, payload: cualquier texto → **Publish**.

Con la utilidad de línea de comandos de Mosquitto:

```bash
mosquitto_pub -h test.mosquitto.org -t test/topic -m "hola desde MQTT Explorer"
```

La app debe mostrar `Recibido en test/topic (QoS 1): hola desde MQTT Explorer`.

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

## Preguntas de cierre (guía para redactar)

- **Qué aprendiste**: modelo publicación/suscripción; rol del broker como intermediario;
  diferencia entre topic, filtro con comodines (`+`, `#`) y mensaje; qué significa QoS 0/1/2
  en garantías de entrega; ciclo de vida de la conexión y reconexión automática.
- **Dónde aplicarlo**: IoT y domótica (sensores y actuadores), telemetría industrial,
  notificaciones en tiempo real, apps de monitoreo con ancho de banda limitado.
- **¿Pudiste conectarte?**: descríbelo con la evidencia del registro de la app
  (hora de conexión, suscripción confirmada, mensaje recibido) y el resultado del test
  `MqttManagerIntegrationTest`.
