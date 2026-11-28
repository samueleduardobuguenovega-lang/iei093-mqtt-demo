# Paho uses reflection-free callbacks, but keep the client classes explicit
# so a future release build with minification does not strip them.
-keep class org.eclipse.paho.client.mqttv3.** { *; }
-dontwarn org.eclipse.paho.client.mqttv3.**
