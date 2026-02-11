package com.entradags.entradaverifieruseragent.credentials

import android.content.Context
import org.multipaz.crypto.EcPrivateKey
import org.multipaz.crypto.X509Cert

/**
 * Utility for loading X.509 certificates and EC private keys from PEM files in Android assets.
 *
 * Reference: multipaz/src/commonMain/kotlin/org/multipaz/crypto/X509Cert.kt
 */
object CertificateLoader {

    /**
     * Load X.509 certificate from PEM file in assets
     *
     * @param context Android context for accessing assets
     * @param assetPath Path to PEM certificate file in assets (e.g., "certificates/employer/iaca.pem")
     * @return Loaded X509Cert instance
     */
    fun loadCertificateFromAssets(context: Context, assetPath: String): X509Cert {
        val inputStream = context.assets.open(assetPath)
        val pemContent = inputStream.bufferedReader().use { it.readText() }
        return X509Cert.fromPem(pemContent)
    }

    /**
     * Load EC private key from PEM file in assets
     *
     * @param context Android context for accessing assets
     * @param assetPath Path to PEM private key file in assets (e.g., "certificates/employer/ds_key.pem")
     * @param certificate The corresponding certificate containing the public key
     * @return Loaded EcPrivateKey instance
     *
     * Note: The certificate is required because EcPrivateKey.fromPem needs the public key
     */
    fun loadPrivateKeyFromAssets(context: Context, assetPath: String, certificate: X509Cert): EcPrivateKey {
        val inputStream = context.assets.open(assetPath)
        val pemContent = inputStream.bufferedReader().use { it.readText() }
        return EcPrivateKey.fromPem(pemContent, certificate.publicKey)
    }
}
