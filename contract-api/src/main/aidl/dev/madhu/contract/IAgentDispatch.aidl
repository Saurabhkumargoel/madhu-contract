/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract;

/**
 * IPC dispatch interface for verified callers.
 * Implementations MUST authenticate callers via Binder.getCallingUid() ->
 * PackageManager.getPackagesForUid() -> GET_SIGNING_CERTIFICATES SHA-256 allowlist.
 */
interface IAgentDispatch {
    int getContractVersion();
    boolean isCallerAuthorized();
    String queryCapabilitiesJson();
    String dispatchAction(in String capability, in String actionId, in String payloadJson);
}
