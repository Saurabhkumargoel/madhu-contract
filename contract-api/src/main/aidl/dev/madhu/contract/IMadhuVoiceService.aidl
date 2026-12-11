/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract;

import dev.madhu.contract.IMadhuVoiceCallback;

/**
 * IPC contract for streaming 16 kHz mono PCM audio from a foreground-app-owned
 * AudioRecord via ParcelFileDescriptor.createPipe() to a Madhu voice engine.
 */
interface IMadhuVoiceService {
    int getContractVersion();
    String startSession(
        in ParcelFileDescriptor pcmReadPipe,
        in String sessionId,
        in String languageTag,
        in IMadhuVoiceCallback callback
    );
    void stopSession(in String sessionId);
    void cancelSession(in String sessionId);
    int getEngineCapabilities();
}
