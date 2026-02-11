package com.entradags.entradaverifieruseragent

import android.content.Context
import android.util.Base64
import android.util.Log
import co.nstant.`in`.cbor.model.*
import org.json.JSONObject
import java.security.SecureRandom

/**
 * Builder for ISO 18013-7 ANNEX C (org-iso-mdoc) credential requests
 *
 * This creates a properly formatted request for the Android Credential Manager API
 * using the org-iso-mdoc protocol with CBOR encoding, encryption keys, and session transcripts.
 *
 * Based on multipaz's VerificationUtil.kt (lines 159-239):
 * multipaz/src/commonMain/kotlin/org/multipaz/verification/VerificationUtil.kt
 */

data class MdlRequestResult(
    val requestJson: String,
    val ephemeralPrivateKey: java.security.PrivateKey,
    val nonce: ByteArray
)

object IsoMdlRequestBuilder {

    /**
     * Builds a complete ISO 18013-7 ANNEX C request for requesting mDL credentials
     *
     * @param context Android context for getting app origin from signing certificate
     * @return JSON string ready to send to Credential Manager
     */
    fun buildRequest(context: Context): MdlRequestResult {
        // 1. Generate encryption key pair (ephemeral - fresh for each request)
        val keyPair = CryptoUtils.generateEcP256KeyPair()
        val publicKey = keyPair.public
        val privateKey = keyPair.private

        // 2. Generate random nonce (16 bytes for security)
        val nonce = ByteArray(16)
        SecureRandom().nextBytes(nonce)

        // 3. Build encryption info CBOR array
        // Format: ["dcapi", {nonce: <bytes>, recipientPublicKey: <COSE_Key>}]
        val encryptionInfo = CborUtils.buildArray {
            add(UnicodeString("dcapi"))
            add(CborUtils.buildMap {
                put(UnicodeString("nonce"), ByteString(nonce))
                put(UnicodeString("recipientPublicKey"), CryptoUtils.publicKeyToCoseKey(publicKey))
            })
        }
        val encryptionInfoEncoded = CborUtils.encode(encryptionInfo)
        val encryptionInfoBase64 = Base64.encodeToString(
            encryptionInfoEncoded,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        // 4. Get app origin from signing certificate
        // Format: "android:apk-key-hash:<base64-sha256-of-signing-certificate>"
        val origin = CryptoUtils.getAppOrigin(context)

        // 5. Build dcapi info and compute SHA-256 digest for session transcript
        // dcapiInfo = [<base64-encryptionInfo>, <origin>]
        val dcapiInfo = CborUtils.buildArray {
            add(UnicodeString(encryptionInfoBase64))
            add(UnicodeString(origin))
        }
        val dcapiInfoEncoded = CborUtils.encode(dcapiInfo)
        val dcapiInfoDigest = CryptoUtils.sha256(dcapiInfoEncoded)

        // 6. Build session transcript for ISO 18013-5 with dcapi handover
        // Format: [null, null, ["dcapi", <digest>]]
        val sessionTranscript = CborUtils.buildArray {
            add(SimpleValue.NULL) // DeviceEngagementBytes (null for dcapi)
            add(SimpleValue.NULL) // EReaderKeyBytes (null for dcapi)
            add(CborUtils.buildArray {
                add(UnicodeString("dcapi"))
                add(ByteString(dcapiInfoDigest))
            })
        }

        // 7. Build DeviceRequest with requested claims
        // Requesting basic mDL fields: given_name, family_name, age_over_21
        val deviceRequest = DeviceRequestBuilder.buildDeviceRequest(
            sessionTranscript = sessionTranscript,
            docType = "org.iso.18013.5.1.mDL",
            nameSpaces = mapOf(
                "org.iso.18013.5.1" to mapOf(
                    "given_name" to false,      // intentToRetain = false
                    "family_name" to false,
                    "document_number" to false
                )
            )
        )

        // DEBUG: Log DeviceRequest structure
        Log.d("IsoMdl", "=== DeviceRequest CBOR Structure ===")
        Log.d("IsoMdl", CborUtils.toDebugString(deviceRequest))
        Log.d("IsoMdl", "====================================")

        // 8. Encode DeviceRequest to CBOR and then base64url
        val deviceRequestEncoded = CborUtils.encode(deviceRequest)
        val deviceRequestBase64 = Base64.encodeToString(
            deviceRequestEncoded,
            Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING
        )

        Log.d("IsoMdl", "DeviceRequest base64: $deviceRequestBase64")
        Log.d("IsoMdl", "DeviceRequest hex: ${deviceRequestEncoded.joinToString("") { "%02x".format(it) }}")

        // 9. Build final JSON request for Android Credential Manager
        // W3C Digital Credentials API format requires "requests" array wrapper
        // See VerificationUtil.kt lines 118-120
        val request = JSONObject().apply {
            put("requests", org.json.JSONArray().apply {
                put(JSONObject().apply {
                    put("protocol", "org-iso-mdoc")
                    put("data", JSONObject().apply {
                        put("deviceRequest", deviceRequestBase64)
                        put("encryptionInfo", encryptionInfoBase64)
                    })
                })
            })
        }.toString()

        Log.d("IsoMdl", "=== FINAL REQUEST JSON ===")
        Log.d("IsoMdl", JSONObject(request).toString(2))  // Pretty-print
        Log.d("IsoMdl", "==========================")
        Log.d("IsoMdl", "Origin: $origin")

//        return request
        return MdlRequestResult(request, privateKey, nonce)
    }
}
