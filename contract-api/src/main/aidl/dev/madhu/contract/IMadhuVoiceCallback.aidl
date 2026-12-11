/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract;

/**
 * Callback interface for asynchronous voice engine events.
 * Implemented by the foreground caller and passed to IMadhuVoiceService.
 */
interface IMadhuVoiceCallback {
    oneway void onPartialResult(in String sessionId, in String transcript, float confidence);
    oneway void onFinalResult(in String sessionId, in String transcript, float confidence);
    oneway void onSessionPreempted(in String sessionId, in String preemptedByPackage);
    oneway void onError(in String sessionId, int errorCode, in String message);
}
