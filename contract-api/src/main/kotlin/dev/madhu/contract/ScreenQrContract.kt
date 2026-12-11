/*
 * Copyright 2026 Madhu Project Contributors
 * SPDX-License-Identifier: Apache-2.0
 */

package dev.madhu.contract

/**
 * IPC contract (v1) for zero-permission screen & image QR scanning.
 *
 * Third-party apps integrate with zero CAMERA, STORAGE, or INTERNET permissions
 * by launching [ACTION_SCAN_SCREEN_QR] or sharing an `image/*` via [ACTION_SEND],
 * or by streaming an in-RAM PNG through a `ContentProvider.openPipeHelper` URI
 * to bypass the 1 MB Binder transaction cap.
 */
object ScreenQrContract {
    const val CONTRACT_VERSION = 1

    /** Primary Intent action to trigger Madhu QR screen/overlay scan. */
    const val ACTION_SCAN_SCREEN_QR = "dev.madhu.action.SCAN_SCREEN_QR"

    /** Standard Android share action for direct image/* QR decoding. */
    const val ACTION_SEND = "android.intent.action.SEND"

    const val MIME_TYPE_IMAGE_ANY = "image/*"
    const val MIME_TYPE_PNG = "image/png"

    /** Intent flag value for FLAG_GRANT_READ_URI_PERMISSION (avoiding android.* import). */
    const val FLAG_GRANT_READ_URI_PERMISSION = 0x00000001

    /** Authority suffix for ContentProvider.openPipeHelper in-RAM PNG pipes. */
    const val PIPE_PROVIDER_AUTHORITY_SUFFIX = ".madhu.qr.pipe"
    const val PIPE_URI_PATH = "frame"

    /**
     * Conservative payload threshold (256 KB) below the 1 MB Android Binder cap.
     * Images larger than this MUST be transferred via a ContentProvider PNG pipe URI.
     */
    const val MAX_SAFE_BINDER_BYTES = 262_144

    /** Structured result list extra key (serialized JSON array or Parcelable list). */
    const val EXTRA_QR_RESULTS = "dev.madhu.extra.QR_RESULTS"
    const val EXTRA_ERROR_CODE = "dev.madhu.extra.ERROR_CODE"
    const val EXTRA_PIPE_URI = "dev.madhu.extra.PIPE_URI"
    const val EXTRA_STREAM = "android.intent.extra.STREAM"
    const val EXTRA_CALLER_HINTS = "dev.madhu.extra.CALLER_HINTS"

    const val ERROR_NONE = 0
    const val ERROR_FLAG_SECURE = 1001
    const val ERROR_NO_QR_FOUND = 1002
    const val ERROR_PIPE_READ_FAILED = 1003
    const val ERROR_UNSUPPORTED_IMAGE = 1004
    const val ERROR_CANCELLED = 1005

    /** Pixel bounding box of a detected QR symbol in source image coordinates. */
    data class QrBounds(
        val left: Int,
        val top: Int,
        val right: Int,
        val bottom: Int,
    )

    /** Structured QR scan outcome returned via [EXTRA_QR_RESULTS]. */
    data class QrResult(
        val payload: String,
        val format: String,
        val bounds: QrBounds? = null,
        val errorCode: Int = ERROR_NONE,
    )

    /** Pure-JVM representation of an Android Intent for 3rd-party builders. */
    data class QrIntentSpec(
        val action: String,
        val mimeType: String? = null,
        val flags: Int = 0,
        val extras: Map<String, Any?> = emptyMap(),
    )

    /** Builds a zero-permission screen QR scan request spec. */
    fun buildScanScreenQrSpec(hints: Map<String, String> = emptyMap()): QrIntentSpec {
        val extras = if (hints.isEmpty()) emptyMap() else mapOf(EXTRA_CALLER_HINTS to hints)
        return QrIntentSpec(action = ACTION_SCAN_SCREEN_QR, extras = extras)
    }

    /** Builds an ACTION_SEND image/* or openPipeHelper PNG URI request spec. */
    fun buildSendImageSpec(
        contentUri: String,
        mimeType: String = MIME_TYPE_PNG,
    ): QrIntentSpec {
        require(contentUri.startsWith("content://")) {
            "QR image URI must use content:// scheme (openPipeHelper or FileProvider)"
        }
        return QrIntentSpec(
            action = ACTION_SEND,
            mimeType = mimeType,
            flags = FLAG_GRANT_READ_URI_PERMISSION,
            extras = mapOf(
                EXTRA_STREAM to contentUri,
                EXTRA_PIPE_URI to contentUri,
            ),
        )
    }

    /** Builds the canonical ContentProvider openPipeHelper URI for in-RAM PNG streaming. */
    fun buildPipeUri(callerPackage: String, frameToken: String): String {
        require(callerPackage.isNotBlank()) { "callerPackage must not be blank" }
        require(frameToken.isNotBlank()) { "frameToken must not be blank" }
        return "content://$callerPackage$PIPE_PROVIDER_AUTHORITY_SUFFIX/$PIPE_URI_PATH/$frameToken"
    }

    /** Parses structured [QrResult] entries from a map-based extras payload. */
    @Suppress("UNCHECKED_CAST")
    fun parseResults(extras: Map<String, Any?>): List<QrResult> {
        val rawList = extras[EXTRA_QR_RESULTS] as? List<Map<String, Any?>> ?: return emptyList()
        return rawList.mapNotNull { entry ->
            val payload = entry["payload"] as? String ?: return@mapNotNull null
            val format = entry["format"] as? String ?: "QR_CODE"
            val errorCode = (entry["errorCode"] as? Number)?.toInt() ?: ERROR_NONE
            val boundsMap = entry["bounds"] as? Map<String, Any?>
            val bounds = boundsMap?.let {
                QrBounds(
                    left = (it["left"] as? Number)?.toInt() ?: 0,
                    top = (it["top"] as? Number)?.toInt() ?: 0,
                    right = (it["right"] as? Number)?.toInt() ?: 0,
                    bottom = (it["bottom"] as? Number)?.toInt() ?: 0,
                )
            }
            QrResult(payload = payload, format = format, bounds = bounds, errorCode = errorCode)
        }
    }
}
