# Madhu IPC Protocol Specification (v1)

`madhu-contract` defines the pure-IPC v1 contract between Madhu core apps, voice engines, and third-party Android plugins. All contracts are Apache-2.0 licensed, zero-proprietary-SDK, and consumed via Git submodule + Gradle `includeBuild("madhu-contract")`.

---

## 1. 10-Line Copy-Paste Integration: Call Madhu QR (Zero Permissions)

Any third-party Android app can scan a screen or QR code with **zero** `CAMERA`, `STORAGE`, or `INTERNET` permissions:

```kotlin
// 1. Add includeBuild("madhu-contract") in settings.gradle.kts & implementation("dev.madhu.contract:contract-api")
private val qrLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
    val payload = res.data?.getStringExtra(ScreenQrContract.EXTRA_QR_RESULTS)
    val err = res.data?.getIntExtra(ScreenQrContract.EXTRA_ERROR_CODE, ScreenQrContract.ERROR_NONE)
    if (err == ScreenQrContract.ERROR_NONE && payload != null) handleQrPayload(payload)
}

fun launchMadhuQrScan() {
    val intent = Intent(ScreenQrContract.ACTION_SCAN_SCREEN_QR)
    qrLauncher.launch(intent)
}
```

---

## 2. Screen & Image QR Contract (`ScreenQrContract.kt`)

### Intent Actions & MIME Types
| Constant | Value | Purpose |
| --- | --- | --- |
| `ACTION_SCAN_SCREEN_QR` | `dev.madhu.action.SCAN_SCREEN_QR` | Trigger Madhu QR screen/overlay scan |
| `ACTION_SEND` | `android.intent.action.SEND` | Share an `image/*` or in-RAM PNG pipe URI |
| `MIME_TYPE_IMAGE_ANY` | `image/*` | Generic image share MIME |
| `MIME_TYPE_PNG` | `image/png` | Canonical pipe PNG MIME |

### Extras & `ContentProvider.openPipeHelper` In-RAM PNG Pipe
- `EXTRA_QR_RESULTS` (`dev.madhu.extra.QR_RESULTS`): Structured list of `{ payload, format, bounds: { left, top, right, bottom }, errorCode }`.
- `EXTRA_ERROR_CODE` (`dev.madhu.extra.ERROR_CODE`): Top-level error code (`Int`).
- `EXTRA_PIPE_URI` / `android.intent.extra.STREAM`: `content://<callerPackage>.madhu.qr.pipe/frame/<token>`.
- **Binder Cap Bypass**: Payloads > `MAX_SAFE_BINDER_BYTES` (`262144` bytes / 256 KB) MUST be streamed via `ContentProvider.openPipeHelper` with `FLAG_GRANT_READ_URI_PERMISSION` (`0x00000001`) instead of raw Binder extras (1 MB Binder cap).

### QR Error Codes
| Code | Constant | Meaning |
| --- | --- | --- |
| `0` | `ERROR_NONE` | Scan succeeded |
| `1001` | `ERROR_FLAG_SECURE` | Target window has `FLAG_SECURE` set |
| `1002` | `ERROR_NO_QR_FOUND` | No QR symbol detected |
| `1003` | `ERROR_PIPE_READ_FAILED` | Failed reading `openPipeHelper` PNG stream |
| `1004` | `ERROR_UNSUPPORTED_IMAGE` | Unsupported image format or corrupt stream |
| `1005` | `ERROR_CANCELLED` | User or caller cancelled scan |

---

## 3. Voice Engine Contract (`IMadhuVoiceService.aidl`, `IMadhuVoiceCallback.aidl`, `VoiceEngineContract.kt`)

### Audio & Pipe Spec
- Foreground app owns `AudioRecord` (`SAMPLE_RATE_HZ = 16000`, `CHANNEL_COUNT = 1`, `BITS_PER_SAMPLE = 16`, `BYTES_PER_SECOND = 32000`).
- Audio is streamed over `ParcelFileDescriptor.createPipe()` (`PIPE_READ_CHUNK_BYTES = 4096`).
- Caller maintains a non-blocking **8-second (256 KB)** `PcmRingBuffer` (`RING_BUFFER_DURATION_SECONDS = 8`, `RING_BUFFER_CAPACITY_BYTES = 262144`) to replay audio on `ERROR_EPIPE` (`2001`) or `ERROR_DEAD_OBJECT` (`2002`).

### AIDL Methods
`IMadhuVoiceService`:
- `int getContractVersion()` -> returns `1`
- `String startSession(in ParcelFileDescriptor pcmReadPipe, in String sessionId, in String languageTag, in IMadhuVoiceCallback callback)`
- `void stopSession(in String sessionId)`
- `void cancelSession(in String sessionId)`
- `int getEngineCapabilities()`

`IMadhuVoiceCallback`:
- `oneway void onPartialResult(in String sessionId, in String transcript, float confidence)`
- `oneway void onFinalResult(in String sessionId, in String transcript, float confidence)`
- `oneway void onSessionPreempted(in String sessionId, in String preemptedByPackage)` (`CALLBACK_SESSION_PREEMPTED = "SESSION_PREEMPTED"`, `ERROR_SESSION_PREEMPTED = 2003`)
- `oneway void onError(in String sessionId, int errorCode, in String message)`

### Deterministic Lookup Priority
1. `EXTERNAL_MADHU_STT` (`io.github.fossrevive.stt*`, legacy `com.madhumangal.stt*` / `dev.madhu.stt*`)
2. `MADHUMANGAL_FALLBACK` (`io.github.fossrevive.madhumangal*`, legacy `com.madhumangal*` / `dev.madhu.mangal*`)
3. `SYSTEM_SPEECH_RECOGNIZER` (`android.speech.SpeechRecognizer`)

---

## 4. Caller Authentication (`IAgentDispatch.aidl`, `CallerAuthSpec.kt`)

- `IAgentDispatch` methods: `getContractVersion()`, `isCallerAuthorized()`, `queryCapabilitiesJson()`, `dispatchAction(capability, actionId, payloadJson)`.
- **Verification Chain**: `Binder.getCallingUid()` -> `PackageManager.getPackagesForUid()` -> `GET_SIGNING_CERTIFICATES` SHA-256 allowlist (`CallerAuthSpec.verifyCallerCertificates`).
- `REQUIRES_SIGNATURE_PROTECTION_LEVEL = false` (no `protectionLevel="signature"` lock-in).
- `TRUST_BARE_INTENT_CALLER_EXTRAS = false` (never trust spoofable bare-Intent caller extras).

---

## 5. Dev-Flavor DB Inspector (`DbInspectorContract.kt`)

- `DEV_FLAVOR_ONLY = true`, `READ_ONLY = true`.
- Authority: `<applicationId>.madhu.db.inspector`
- URIs: `content://<authority>/tables`, `/room_schema`, `/embedding_stats`.
- **Mandatory Redaction**: Any column matching `SECRET_COLUMN_PATTERNS` (`tink`, `keyset`, `vault`, `secret`, `cipher`, `master_key`, `private_key`, `token`, `password`, `salt`, `hmac`) MUST be replaced with `[REDACTED_SECRET]` via `DbInspectorContract.redactRow(...)`.

---

## 6. Zero-PR Plugin Discovery (`PluginMetadataContract.kt`)

Plugins declare `<intent-filter>` with action `dev.madhu.action.DISCOVER_PLUGIN` and `<meta-data>`:
- `dev.madhu.contract.version` = `1` (`CURRENT_CONTRACT_VERSION`)
- `dev.madhu.contract.capability` = `screen_tool` | `text_action` | `voice_engine` | `db_inspector`
- `dev.madhu.contract.display_name` = Human-readable plugin title
- `dev.madhu.contract.entrypoint_action` = Intent action to launch the plugin

---

## 7. Canonical Ecosystem Package IDs (`EcosystemPackages.kt`)

All official Madhu ecosystem apps use reverse-DNS `io.github.fossrevive.*` `applicationId`s. Legacy `com.madhumangal.*` constants are retained as `LEGACY_*` fallback aliases for transition-period discovery:

| Constant | Canonical `applicationId` | Legacy Alias (`LEGACY_*`) |
| --- | --- | --- |
| `MADHUMANGAL` | `io.github.fossrevive.madhumangal` | `com.madhumangal` |
| `MADHUMANGAL_BETA` | `io.github.fossrevive.madhumangal.beta` | `com.madhumangal.beta` |
| `MADHU_QR` | `io.github.fossrevive.qr` | `com.madhumangal.qr` |
| `MADHU_STT` | `io.github.fossrevive.stt` | `com.madhumangal.stt` |
| `MADHU_ASSISTANT` | `io.github.fossrevive.assistant` | `com.madhumangal.assistant` |
| `MADHU_DB_VIEWER` | `io.github.fossrevive.dbviewer` | `com.madhumangal.dbviewer` |
| `MADHU_TOGGLES` | `io.github.fossrevive.toggles` | `com.madhumangal.toggles` |
