package cl.iei093.mqttdemo

/**
 * Validation rules for MQTT topic names and topic filters, following the
 * MQTT 3.1.1 specification (section 4.7).
 *
 * Kept free of Android dependencies so it can be unit-tested on the JVM.
 */
object MqttTopicRules {

    /** The specification limits a topic or filter to 65535 UTF-8 encoded bytes. */
    private const val MAX_BYTES = 65535

    private const val LEVEL_SEPARATOR = '/'
    private const val SINGLE_LEVEL = '+'
    private const val MULTI_LEVEL = '#'
    private const val NULL_CHAR = '\u0000'

    /**
     * A publish topic is a concrete topic name: it must not contain the
     * wildcards `+` or `#`, because those only exist in subscriptions.
     */
    fun isValidPublishTopic(topic: String): Boolean {
        if (topic.isEmpty() || !isWithinSizeLimit(topic) || topic.contains(NULL_CHAR)) {
            return false
        }
        return !topic.contains(SINGLE_LEVEL) && !topic.contains(MULTI_LEVEL)
    }

    /**
     * A subscription uses a topic filter, where `+` matches a single level and
     * `#` matches the remaining levels. Both must occupy an entire level, and
     * `#` must be the last one.
     */
    fun isValidSubscribeFilter(filter: String): Boolean {
        if (filter.isEmpty() || !isWithinSizeLimit(filter) || filter.contains(NULL_CHAR)) {
            return false
        }

        val levels = filter.split(LEVEL_SEPARATOR)
        levels.forEachIndexed { index, level ->
            if (level.contains(MULTI_LEVEL)) {
                if (level != MULTI_LEVEL.toString()) return false
                if (index != levels.lastIndex) return false
            }
            if (level.contains(SINGLE_LEVEL) && level != SINGLE_LEVEL.toString()) {
                return false
            }
        }
        return true
    }

    private fun isWithinSizeLimit(value: String): Boolean =
        value.toByteArray(Charsets.UTF_8).size <= MAX_BYTES
}
