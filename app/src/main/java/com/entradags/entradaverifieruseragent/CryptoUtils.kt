package com.entradags.entradaverifieruseragent

import android.content.Context
import android.content.pm.PackageManager
import android.util.Base64
import co.nstant.`in`.cbor.model.ByteString
import co.nstant.`in`.cbor.model.DataItem
import co.nstant.`in`.cbor.model.NegativeInteger
import co.nstant.`in`.cbor.model.UnsignedInteger
import org.bouncycastle.jce.ECNamedCurveTable
import org.bouncycastle.jce.provider.BouncyCastleProvider
import java.math.BigInteger
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Security


/**
 * Crypto utilities for key generation and origin calculation
 *
 * Based on multipaz's crypto utilities:
 * multipaz/src/commonMain/kotlin/org/multipaz/crypto/Crypto.kt
 * multipaz-dcapi/src/androidMain/kotlin/org/multipaz/digitalcredentials/DigitalCredentials.android.kt
 */
object CryptoUtils {
    init {
        // Add BouncyCastle as security provider
//        Security.addProvider(BouncyCastleProvider())
        if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
            Security.addProvider(BouncyCastleProvider())
        }
    }

    /**
     * Generate EC P-256 key pair for encryption
     */
    fun generateEcP256KeyPair(): KeyPair {
        // Explicitly use BouncyCastle (BC) to ensure consistent behavior
        val kpg = KeyPairGenerator.getInstance("EC")
        val ecSpec = java.security.spec.ECGenParameterSpec("secp256r1")
        kpg.initialize(ecSpec, SecureRandom())
        return kpg.generateKeyPair()
    }

    /**
     * Compute SHA-256 hash of data
     */
    fun sha256(data: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(data)
    }

    /**
     * Get Android app origin from signing certificate
     *
     * Format: "android:apk-key-hash:<base64-sha256-of-signing-certificate>"
     * Example: "android:apk-key-hash:Xl7dB9csSYQQbYqP0sSJUdUUMDi4KMy0HO0EHvKNZ/g="
     *
     * Reference: multipaz-dcapi/src/androidMain/kotlin/org/multipaz/digitalcredentials/DigitalCredentials.android.kt:462-464
     */
    fun getAppOrigin(context: Context): String {
        val pm = context.packageManager

        val pkgInfo = pm.getPackageInfo(
            context.packageName,
            PackageManager.GET_SIGNING_CERTIFICATES
        )

        val signatures = pkgInfo.signingInfo!!.apkContentsSigners
        val cert = signatures[0].toByteArray()

        val hash = sha256(cert)
        val base64Hash = Base64.encodeToString(hash, Base64.NO_WRAP)

        return "android:apk-key-hash:$base64Hash"
    }

    /**
     * Convert EC public key to COSE_Key format (CBOR map)
     *
     * Based on RFC 8152 section 13.1.1
     */
    fun publicKeyToCoseKey(publicKey: PublicKey): DataItem {
        val ecPublicKey = publicKey as java.security.interfaces.ECPublicKey
        val point = ecPublicKey.w

        // FIX: Ensure strictly 32 bytes with correct padding
        val xBytes = point.affineX.to32ByteArray()
        val yBytes = point.affineY.to32ByteArray()

        return CborUtils.buildMap {
            put(UnsignedInteger(1), UnsignedInteger(2))         // kty: EC2 (2)
            put(UnsignedInteger(3), NegativeInteger(-7))        // alg: ES256 (-7)
            put(NegativeInteger(-1), UnsignedInteger(1))        // crv: P-256 (1)
            put(NegativeInteger(-2), ByteString(xBytes))        // x coordinate
            put(NegativeInteger(-3), ByteString(yBytes))        // y coordinate
        }
    }

    /**
     * Convert BigInteger to byte array without sign bit
     */
    private fun BigInteger.toByteArrayUnsigned(): ByteArray {
        val bytes = this.toByteArray()
        // Remove leading zero byte if present (sign bit for positive numbers)
        return if (bytes[0] == 0.toByte() && bytes.size > 1) {
            bytes.copyOfRange(1, bytes.size)
        } else {
            bytes
        }
    }
    private fun BigInteger.to32ByteArray(): ByteArray {
        val signedBytes = this.toByteArray()
        return when {
            // Case 1: 33 bytes (sign bit 00 at start) -> strip it
            signedBytes.size == 33 && signedBytes[0] == 0.toByte() -> {
                signedBytes.copyOfRange(1, 33)
            }
            // Case 2: 32 bytes -> correct
            signedBytes.size == 32 -> {
                signedBytes
            }
            // Case 3: < 32 bytes -> pad with leading zeros
            signedBytes.size < 32 -> {
                val padded = ByteArray(32)
                System.arraycopy(signedBytes, 0, padded, 32 - signedBytes.size, signedBytes.size)
                padded
            }
            else -> throw IllegalArgumentException("Key coordinate too large")
        }
    }
}
