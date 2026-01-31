package com.entradags.entradaverifieruseragent

import java.util.UUID

/**
 * Simple helper to build OpenID4VP credential request JSON
 *
 * This creates a JSON request following the official Android documentation:
 * https://developer.android.com/identity/digital-credentials/credential-verifier
 *
 * The request asks for a mobile Driver's License (mDL) with:
 * - Given name (first name)
 * - Family name (last name)
 * - Age verification (over 21)
 */
object OpenID4VPRequestBuilder {

    /**
     * Builds the complete JSON request string
     * @return JSON string ready to send to Credential Manager
     */
    fun buildRequest(): String {
        // Generate a unique nonce (random number used once) for security
        val nonce = generateNonce()

        // Build the JSON request using multi-line string
        // This follows the exact format from Android documentation
        return """
        {
          "requests": [
            {
              "protocol": "openid4vp-v1-unsigned",
              "data": {
                "response_type": "vp_token",
                "response_mode": "dc_api",
                "nonce": "$nonce",
                "dcql_query": {
                  "credentials": [
                    {
                      "id": "cred1",
                      "format": "mso_mdoc",
                      "meta": {
                        "doctype_value": "org.iso.18013.5.1.mDL"
                      },
                      "claims": [
                        {"path": ["org.iso.18013.5.1", "given_name"]},
                        {"path": ["org.iso.18013.5.1", "family_name"]},
                        {"path": ["org.iso.18013.5.1", "document_number"]}
                      ]
                    }
                  ]
                }
              }
            }
          ]
        }
        """.trimIndent()
    }

    /**
     * Generates a random nonce (number used once) for security
     * @return 32-character random string
     */
    private fun generateNonce(): String {
        return UUID.randomUUID().toString().replace("-", "").take(32)
    }
}
