package com.entradags.entradaverifieruseragent

import java.util.UUID

/**
 * Simple helper to build ISO mDL credential request JSON
 *
 * This creates a JSON request using the ISO 18013-5 protocol for mobile Driver's License.
 * This is the direct mDL protocol (different from OpenID4VP).
 *
 * The request asks for a mobile Driver's License (mDL) with:
 * - Given name (first name)
 * - Family name (last name)
 * - Age verification (over 21)
 */
object IsoMdlRequestBuilder {

    /**
     * Builds the complete JSON request string
     * @return JSON string ready to send to Credential Manager
     */
    fun buildRequest(): String {
        // Generate a unique nonce (random number used once) for security
        val nonce = generateNonce()

        // Build the JSON request using multi-line string
        // This uses the ISO 18013-5 mDL protocol
        return """
        {
          "requests": [
            {
              "protocol": "org.iso.18013.5.1.mDL",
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
                        {"path": ["org.iso.18013.5.1", "age_over_21"]}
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
