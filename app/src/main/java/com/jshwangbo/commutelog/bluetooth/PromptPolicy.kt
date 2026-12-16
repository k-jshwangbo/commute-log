package com.jshwangbo.commutelog.bluetooth

/** 블루투스 연결 이벤트에 대해 "기록하시겠습니까?" 알림을 띄울지 판단한다. */
object PromptPolicy {
    /** 시동을 껐다 켜거나 연결이 불안정할 때 알림이 반복되지 않도록 두는 간격. */
    const val MIN_INTERVAL_MS = 5 * 60_000L

    fun shouldPrompt(
        onboardingDone: Boolean,
        carAddress: String?,
        connectedAddress: String?,
        isRecording: Boolean,
        lastPromptAt: Long,
        now: Long,
    ): Boolean {
        if (!onboardingDone || isRecording) return false
        if (carAddress == null || !carAddress.equals(connectedAddress, ignoreCase = true)) {
            return false
        }
        // 시계가 뒤로 돌아간 경우(음수)에는 막지 않는다.
        return now - lastPromptAt !in 0 until MIN_INTERVAL_MS
    }
}
