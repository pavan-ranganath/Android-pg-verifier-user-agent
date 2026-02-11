package com.entradags.entradaverifieruseragent

import co.nstant.`in`.cbor.CborEncoder
import co.nstant.`in`.cbor.model.DataItem
import co.nstant.`in`.cbor.model.Array as CborArray
import co.nstant.`in`.cbor.model.Map as CborMap
import java.io.ByteArrayOutputStream

/**
 * CBOR encoding utilities
 *
 * Based on multipaz's CBOR patterns:
 * "multipaz/src/commonMain/kotlin/org/multipaz/cbor/\*"
 */
object CborUtils {
    /**
     * Encode a CBOR DataItem to bytes
     */
    fun encode(dataItem: DataItem): ByteArray {
        val outputStream = ByteArrayOutputStream()
        CborEncoder(outputStream).encode(dataItem)
        return outputStream.toByteArray()
    }

    /**
     * Build a CBOR array with DSL-style builder
     */
    fun buildArray(builder: MutableList<DataItem>.() -> Unit): CborArray {
        val items = mutableListOf<DataItem>()
        items.builder()
        return CborArray().apply {
            items.forEach { add(it) }
        }
    }


    /**
     * Build a CBOR map with DSL-style builder
     */
    fun buildMap(builder: MutableMap<DataItem, DataItem>.() -> Unit): CborMap {
        val items = mutableMapOf<DataItem, DataItem>()
        items.builder()
        return CborMap().apply {
            items.forEach { (k, v) -> put(k, v) }
        }
    }

    /**
     * Create a Tag 24 (encoded CBOR) wrapper for a DataItem
     *
     * Tag 24 indicates "Encoded CBOR data item" per RFC 8949
     * Required for ISO 18013-5 itemsRequest and deviceRequestInfo
     */
    fun createTag24(dataItem: DataItem): co.nstant.`in`.cbor.model.ByteString {
        val encoded = encode(dataItem)
        val byteString = co.nstant.`in`.cbor.model.ByteString(encoded)
        byteString.setTag(24)
        return byteString
    }

    /**
     * Convert CBOR DataItem to human-readable string for debugging
     */
    fun toDebugString(dataItem: DataItem, indent: Int = 0): String {
        val spaces = "  ".repeat(indent)
        return when (dataItem) {
            is co.nstant.`in`.cbor.model.UnicodeString -> "\"${dataItem.string}\""
            is co.nstant.`in`.cbor.model.ByteString -> {
                val tag = if (dataItem.hasTag()) " (tag ${dataItem.tag.value})" else ""
                "ByteString[${dataItem.bytes.size} bytes]$tag"
            }
            is co.nstant.`in`.cbor.model.UnsignedInteger -> dataItem.value.toString()
            is co.nstant.`in`.cbor.model.NegativeInteger -> dataItem.value.toString()
            is co.nstant.`in`.cbor.model.SimpleValue -> when {
                dataItem == co.nstant.`in`.cbor.model.SimpleValue.NULL -> "null"
                dataItem == co.nstant.`in`.cbor.model.SimpleValue.TRUE -> "true"
                dataItem == co.nstant.`in`.cbor.model.SimpleValue.FALSE -> "false"
                else -> dataItem.toString()
            }
            is CborArray -> {
                val items = dataItem.dataItems.joinToString(",\n$spaces  ") { toDebugString(it, indent + 1) }
                "[\n$spaces  $items\n$spaces]"
            }
            is CborMap -> {
                val items = dataItem.keys.map { key ->
                    "${toDebugString(key, indent + 1)}: ${toDebugString(dataItem.get(key), indent + 1)}"
                }.joinToString(",\n$spaces  ")
                "{\n$spaces  $items\n$spaces}"
            }
            else -> dataItem.toString()
        }
    }
 }