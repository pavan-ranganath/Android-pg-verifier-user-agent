package com.entradags.entradaverifieruseragent

import co.nstant.`in`.cbor.model.*

/**
 * Build ISO 18013-5 DeviceRequest structures
 *
 * Based on multipaz's DeviceRequest builder:
 * multipaz/src/commonMain/kotlin/org/multipaz/mdoc/request/DeviceRequest.kt
 * multipaz/src/commonMain/kotlin/org/multipaz/mdoc/request/DocRequest.kt
 */
object DeviceRequestBuilder {

    /**
     * Build a DeviceRequest with session transcript and document requests
     *
     * CRITICAL: itemsRequest must be wrapped in Tag 24 (encoded CBOR) per ISO 18013-5
     * CRITICAL: deviceRequestInfo is required for iOS 26 compatibility
     *
     * @param sessionTranscript CBOR array containing session transcript data
     * @param docType Document type (e.g., "org.iso.18013.5.1.mDL")
     * @param nameSpaces Map of namespace to data elements with intentToRetain flags
     * @return CBOR DataItem representing the DeviceRequest
     */
    fun buildDeviceRequest(
        sessionTranscript: DataItem,
        docType: String,
        nameSpaces: Map<String, Map<String, Boolean>>
    ): DataItem {
        // Build ItemsRequest for each namespace
        val itemsRequestMap = mutableMapOf<DataItem, DataItem>()
        nameSpaces.forEach { (namespaceName, elements) ->
            val elementMap = mutableMapOf<DataItem, DataItem>()
            elements.forEach { (elementName, intentToRetain) ->
                elementMap[UnicodeString(elementName)] = if (intentToRetain) SimpleValue.TRUE else SimpleValue.FALSE
            }
            itemsRequestMap[UnicodeString(namespaceName)] = Map().apply {
                elementMap.forEach { (k, v) -> put(k, v) }
            }
        }

        // Build ItemsRequest CBOR map
        val itemsRequest = Map().apply {
            put(UnicodeString("docType"), UnicodeString(docType))
            put(UnicodeString("nameSpaces"), Map().apply {
                itemsRequestMap.forEach { (k, v) -> put(k, v) }
            })
        }

        // CRITICAL: Wrap itemsRequest in Tag 24 (encoded CBOR) per ISO 18013-5
        // See DocRequest.kt line 122: itemsRequest = itemsRequestBytes.asTaggedEncodedCbor
        val itemsRequestTagged = CborUtils.createTag24(itemsRequest)

        // Build DocRequest (single document request without readerAuth)
        val docRequest = Map().apply {
            put(UnicodeString("itemsRequest"), itemsRequestTagged)
            // No readerAuth for unsigned requests
        }

        // Build DeviceRequestInfo (required for iOS 26 and version 1.1)
        // See VerificationUtil.kt lines 202-212
        val deviceRequestInfo = buildDeviceRequestInfo()
        val deviceRequestInfoTagged = CborUtils.createTag24(deviceRequestInfo)

        // Build final DeviceRequest (version 1.1 for deviceRequestInfo support)
        return Map().apply {
//            put(UnicodeString("version"), UnicodeString("1.0"))
            put(UnicodeString("version"), UnicodeString("1.1"))  // Version 1.1 for deviceRequestInfo
            put(UnicodeString("docRequests"), Array().apply {
                add(docRequest)
            })
            put(UnicodeString("deviceRequestInfo"), deviceRequestInfoTagged)
        }
    }

    /**
     * Build DeviceRequestInfo with UseCase structure
     * Required for iOS 26 compatibility
     */
    private fun buildDeviceRequestInfo(): DataItem {
        // Build UseCase per ISO 18013-5:2021 Amendment 1
        // CRITICAL: DocumentSet.toDataItem() returns an array [0], not a map
        // See multipaz/src/commonMain/kotlin/org/multipaz/mdoc/request/DocumentSet.kt:14-18
        val useCase = Map().apply {
            put(UnicodeString("mandatory"), SimpleValue.TRUE)
            put(UnicodeString("documentSets"), Array().apply {
                // DocumentSet is a CBOR array of docRequestIds, not a map
                add(Array().apply {
                    add(UnsignedInteger(0))  // References first docRequest (index 0)
                })
            })
            // Add purposeHints per ISO 18013-5 clause 10.2.5
            // See UseCase.kt:27-33 - only include if not empty
            //
            // Purpose codes defined by org.iso.jtc1.sc17:
            // 1 = General identification (verifying identity)
            // 2 = Proof of entitlement (access rights, benefits)
            // 3 = Age verification (age restrictions, age-gating)
            // 4 = Financial transaction (payment authorization)
            // Additional codes may be defined for specific use cases
            put(UnicodeString("purposeHints"), Map().apply {
                // General identification (PurposeCode = 1)
                put(UnicodeString("org.iso.jtc1.sc17"), UnsignedInteger(1))
            })
        }

        // Build DeviceRequestInfo
        return Map().apply {
            put(UnicodeString("useCases"), Array().apply {
                add(useCase)
            })
        }
    }
}
