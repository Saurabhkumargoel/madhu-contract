/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

/**
 * IPC contract (v1) for Madhu voice recognition engines.
 *
 * Audio capture is owned by the foreground app via `AudioRecord` and streamed
 * as 16 kHz mono 16-bit PCM over `ParcelFileDescriptor.createPipe()`.
 */
object VoiceEngineContract {
    const val CONTRACT_VERSION = 1

    const val ACTION_BIND_VOICE_SERVICE = "dev.madhu.action.BIND_VOICE_SERVICE"

    /** Required PCM format constants. */
    const val SAMPLE_RATE_HZ = 16_000
    const val CHANNEL_COUNT = 1
    const val BITS_PER_SAMPLE = 16
    const val BYTES_PER_SECOND = SAMPLE_RATE_HZ * CHANNEL_COUNT * (BITS_PER_SAMPLE / 8)

    /** 8-second (256 KB) non-blocking caller ring buffer specification. */
    const val RING_BUFFER_DURATION_SECONDS = 8
    const val RING_BUFFER_CAPACITY_BYTES = 256 * 1024
    const val PIPE_READ_CHUNK_BYTES = 4096

    /** Callback event name for preemption by a higher-priority audio/voice client. */
    const val CALLBACK_SESSION_PREEMPTED = "SESSION_PREEMPTED"

    /** Error codes for pipe/Binder failures and session lifecycle. */
    const val ERROR_NONE = 0
    const val ERROR_EPIPE = 2001
    const val ERROR_DEAD_OBJECT = 2002
    const val ERROR_SESSION_PREEMPTED = 2003
    const val ERROR_AUDIO_FORMAT_UNSUPPORTED = 2004
    const val ERROR_ENGINE_UNAVAILABLE = 2005

    /** Deterministic voice engine lookup priority. */
    enum class VoiceEngineTier(val priority: Int, val packagePrefix: String) {
        EXTERNAL_MADHU_STT(priority = 1, packagePrefix = EcosystemPackages.MADHU_STT),
        MADHUMANGAL_FALLBACK(priority = 2, packagePrefix = EcosystemPackages.MADHUMANGAL),
        SYSTEM_SPEECH_RECOGNIZER(priority = 3, packagePrefix = "android.speech.SpeechRecognizer"),
    }

    val DEFAULT_LOOKUP_PRIORITY: List<VoiceEngineTier> = listOf(
        VoiceEngineTier.EXTERNAL_MADHU_STT,
        VoiceEngineTier.MADHUMANGAL_FALLBACK,
        VoiceEngineTier.SYSTEM_SPEECH_RECOGNIZER,
    )

    private val sttPrefixes = listOf(
        EcosystemPackages.MADHU_STT,
        EcosystemPackages.LEGACY_MADHU_STT,
        "dev.madhu.stt",
    )

    private val madhumangalPrefixes = listOf(
        EcosystemPackages.MADHUMANGAL,
        EcosystemPackages.LEGACY_MADHUMANGAL,
        "dev.madhu.mangal",
    )

    /**
     * Resolves available voice engine tiers in deterministic priority order:
     * external madhu-stt -> madhumangal fallback -> system SpeechRecognizer.
     */
    fun resolveEngineOrder(installedPackages: Set<String>): List<VoiceEngineTier> {
        val available = mutableListOf<VoiceEngineTier>()
        if (installedPackages.any { pkg -> sttPrefixes.any { pkg.startsWith(it) } }) {
            available.add(VoiceEngineTier.EXTERNAL_MADHU_STT)
        }
        if (installedPackages.any { pkg -> madhumangalPrefixes.any { pkg.startsWith(it) } }) {
            available.add(VoiceEngineTier.MADHUMANGAL_FALLBACK)
        }
        // System SpeechRecognizer is always the final fallback tier.
        available.add(VoiceEngineTier.SYSTEM_SPEECH_RECOGNIZER)
        return available
    }

    /** Returns true when the caller should re-bind and replay from the ring buffer. */
    fun shouldReconnectOnError(errorCode: Int): Boolean =
        errorCode == ERROR_EPIPE || errorCode == ERROR_DEAD_OBJECT

    /**
     * Non-blocking 256 KB (8-second) circular PCM buffer owned by the foreground caller
     * to absorb transient pipe stalls or EPIPE/DeadObjectException service restarts.
     */
    class PcmRingBuffer(val capacityBytes: Int = RING_BUFFER_CAPACITY_BYTES) {
        private val buffer = ByteArray(capacityBytes)
        private var writePos = 0
        private var size = 0

        init {
            require(capacityBytes > 0) { "capacityBytes must be positive" }
        }

        @Synchronized
        fun writeNonBlocking(pcmChunk: ByteArray, offset: Int = 0, length: Int = pcmChunk.size): Int {
            if (length <= 0) return 0
            val toWrite = minOf(length, capacityBytes)
            val startOffset = offset + (length - toWrite)
            val firstPart = minOf(toWrite, capacityBytes - writePos)
            System.arraycopy(pcmChunk, startOffset, buffer, writePos, firstPart)
            val remaining = toWrite - firstPart
            if (remaining > 0) {
                System.arraycopy(pcmChunk, startOffset + firstPart, buffer, 0, remaining)
            }
            writePos = (writePos + toWrite) % capacityBytes
            size = minOf(capacityBytes, size + toWrite)
            return toWrite
        }

        @Synchronized
        fun snapshot(): ByteArray {
            val out = ByteArray(size)
            val startPos = (writePos - size + capacityBytes) % capacityBytes
            val firstPart = minOf(size, capacityBytes - startPos)
            System.arraycopy(buffer, startPos, out, 0, firstPart)
            val remaining = size - firstPart
            if (remaining > 0) {
                System.arraycopy(buffer, 0, out, firstPart, remaining)
            }
            return out
        }

        @Synchronized
        fun currentSize(): Int = size

        @Synchronized
        fun clear() {
            writePos = 0
            size = 0
        }
    }
}
