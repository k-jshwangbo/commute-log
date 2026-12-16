package com.jshwangbo.commutelog.bluetooth

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptPolicyTest {
    private val car = "AA:BB:CC:DD:EE:FF"
    private val now = 1_000_000_000L

    private fun shouldPrompt(
        onboardingDone: Boolean = true,
        carAddress: String? = car,
        connectedAddress: String? = car,
        isRecording: Boolean = false,
        lastPromptAt: Long = 0L,
    ) = PromptPolicy.shouldPrompt(
        onboardingDone, carAddress, connectedAddress, isRecording, lastPromptAt, now,
    )

    @Test
    fun `registered car connecting prompts`() {
        assertTrue(shouldPrompt())
    }

    @Test
    fun `address comparison ignores case`() {
        assertTrue(shouldPrompt(connectedAddress = car.lowercase()))
    }

    @Test
    fun `other device does not prompt`() {
        assertFalse(shouldPrompt(connectedAddress = "11:22:33:44:55:66"))
    }

    @Test
    fun `no registered car does not prompt`() {
        assertFalse(shouldPrompt(carAddress = null))
    }

    @Test
    fun `unknown connected device does not prompt`() {
        assertFalse(shouldPrompt(connectedAddress = null))
    }

    @Test
    fun `does not prompt before onboarding is done`() {
        assertFalse(shouldPrompt(onboardingDone = false))
    }

    @Test
    fun `does not prompt while recording`() {
        assertFalse(shouldPrompt(isRecording = true))
    }

    @Test
    fun `reconnect within interval does not prompt`() {
        assertFalse(shouldPrompt(lastPromptAt = now - PromptPolicy.MIN_INTERVAL_MS + 1))
    }

    @Test
    fun `reconnect after interval prompts`() {
        assertTrue(shouldPrompt(lastPromptAt = now - PromptPolicy.MIN_INTERVAL_MS))
    }

    @Test
    fun `last prompt in the future does not block`() {
        assertTrue(shouldPrompt(lastPromptAt = now + 60_000L))
    }
}
