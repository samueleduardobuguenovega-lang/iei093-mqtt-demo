package cl.iei093.mqttdemo

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MqttTopicRulesTest {

    @Test
    fun publishTopicWithoutWildcardsIsValid() {
        assertTrue(MqttTopicRules.isValidPublishTopic("test/topic"))
        assertTrue(MqttTopicRules.isValidPublishTopic("iei093/vergel/temperatura"))
        assertTrue(MqttTopicRules.isValidPublishTopic("/concepto/con/barra/inicial"))
    }

    @Test
    fun publishTopicWithWildcardsIsRejected() {
        assertFalse(MqttTopicRules.isValidPublishTopic("test/+"))
        assertFalse(MqttTopicRules.isValidPublishTopic("test/#"))
        assertFalse(MqttTopicRules.isValidPublishTopic("#"))
    }

    @Test
    fun publishTopicEmptyOrWithNullCharIsRejected() {
        assertFalse(MqttTopicRules.isValidPublishTopic(""))
        assertFalse(MqttTopicRules.isValidPublishTopic("test/topic\u0000x"))
    }

    @Test
    fun publishTopicLongerThanLimitIsRejected() {
        val tooLong = "a".repeat(65536)
        assertFalse(MqttTopicRules.isValidPublishTopic(tooLong))
        assertTrue(MqttTopicRules.isValidPublishTopic("a".repeat(65535)))
    }

    @Test
    fun subscribeFilterAcceptsWildcardsAsWholeLevel() {
        assertTrue(MqttTopicRules.isValidSubscribeFilter("test/topic"))
        assertTrue(MqttTopicRules.isValidSubscribeFilter("test/+"))
        assertTrue(MqttTopicRules.isValidSubscribeFilter("test/#"))
        assertTrue(MqttTopicRules.isValidSubscribeFilter("#"))
        assertTrue(MqttTopicRules.isValidSubscribeFilter("+/sensores/+"))
    }

    @Test
    fun subscribeFilterRejectsWildcardInsideLevel() {
        assertFalse(MqttTopicRules.isValidSubscribeFilter("test/topic+"))
        assertFalse(MqttTopicRules.isValidSubscribeFilter("test/tem#"))
    }

    @Test
    fun subscribeFilterRejectsMultiLevelWildcardNotAtEnd() {
        assertFalse(MqttTopicRules.isValidSubscribeFilter("test/#/temperatura"))
    }

    @Test
    fun subscribeFilterEmptyIsRejected() {
        assertFalse(MqttTopicRules.isValidSubscribeFilter(""))
    }
}
