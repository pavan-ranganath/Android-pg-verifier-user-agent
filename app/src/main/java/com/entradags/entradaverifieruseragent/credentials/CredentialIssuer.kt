package com.entradags.entradaverifieruseragent.credentials

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import org.multipaz.crypto.Algorithm
import org.multipaz.crypto.AsymmetricKey
import org.multipaz.crypto.X509CertChain
import org.multipaz.document.CreateKeySettings
import org.multipaz.document.Document
import org.multipaz.documentstore.DocumentStore
import org.multipaz.documenttype.DocumentType
import org.multipaz.documenttype.createMdocCredentialWithCustomData
import org.multipaz.securearea.SecureArea
import org.multipaz.util.ByteString
import kotlin.random.Random

/**
 * Credential Issuer - Issue mdoc credentials using pre-generated certificates from assets
 *
 * Similar to Swift's addSelfsignedMdocWithCustomData but accepts pre-generated PEM
 * certificates and private keys from assets instead of generating them on-the-fly.
 *
 * Reference: samples/SwiftTestApp/SwiftTestApp/ViewModel.swift:284-363
 */
object CredentialIssuer {

    /**
     * Issue a credential using pre-loaded certificates from assets
     *
     * @param context Android context for loading assets
     * @param documentStore The document store to create document in
     * @param secureArea The secure area for key storage
     * @param documentType The type of credential to issue (EmployerCredential, SchoolCredential, etc.)
     * @param displayName Display name for the document (e.g., "John's Employment Credential")
     * @param typeDisplayName Display name for the document type (e.g., "Employer Credential")
     * @param cardArtResourceName Resource name for card art drawable (e.g., "employer_card_art")
     * @param iacaCertPath Path to IACA certificate in assets (e.g., "certificates/employer/iaca.pem")
     * @param iacaKeyPath Path to IACA private key in assets (e.g., "certificates/employer/iaca_key.pem")
     * @param dsCertPath Path to DS certificate in assets (e.g., "certificates/employer/ds.pem")
     * @param dsKeyPath Path to DS private key in assets (e.g., "certificates/employer/ds_key.pem")
     * @param fieldOverrides Map of field names to custom values (e.g., {"employee_id" to "EMP12345"})
     * @param validityYears Number of years the credential is valid (default: 1)
     * @return The created Document
     */
    suspend fun issueCredentialWithCertificates(
        context: Context,
        documentStore: DocumentStore,
        secureArea: SecureArea,
        documentType: DocumentType,
        displayName: String,
        typeDisplayName: String,
        cardArtResourceName: String,
        iacaCertPath: String,
        iacaKeyPath: String,
        dsCertPath: String,
        dsKeyPath: String,
        fieldOverrides: Map<String, String>,
        validityYears: Int = 1
    ): Document = withContext(Dispatchers.IO) {

        // Load certificates from assets
        val iacaCert = CertificateLoader.loadCertificateFromAssets(context, iacaCertPath)
        val dsCert = CertificateLoader.loadCertificateFromAssets(context, dsCertPath)

        // Load private keys from assets (requires certificates for public keys)
        val iacaPrivateKey = CertificateLoader.loadPrivateKeyFromAssets(context, iacaKeyPath, iacaCert)
        val dsPrivateKey = CertificateLoader.loadPrivateKeyFromAssets(context, dsKeyPath, dsCert)

        // Set validity dates
        val now = Clock.System.now()
        val signedAt = now
        val validFrom = now
        val validUntil = now.plus(validityYears, DateTimeUnit.YEAR)

        // Load card art from drawable resources
        val cardArtResId = context.resources.getIdentifier(
            cardArtResourceName,
            "drawable",
            context.packageName
        )
        val cardArtBytes = if (cardArtResId != 0) {
            context.resources.openRawResource(cardArtResId).readBytes()
        } else {
            // If no card art found, use empty byte array
            ByteArray(0)
        }

        // Create document
        val document = documentStore.createDocument(
            displayName = displayName,
            typeDisplayName = typeDisplayName,
            cardArt = ByteString(cardArtBytes),
            issuerLogo = null,
            authorizationData = null,
            created = now,
            metadata = null
        )

        // Create AsymmetricKey with DS certificate chain and private key
        val dsKey = AsymmetricKey.X509CertifiedExplicit(
            certChain = X509CertChain(certificates = listOf(dsCert)),
            privateKey = dsPrivateKey,
            algorithm = Algorithm.ESP256
        )

        // Create credential with custom data
        documentType.createMdocCredentialWithCustomData(
            document = document,
            secureArea = secureArea,
            createKeySettings = CreateKeySettings(
                algorithm = Algorithm.ESP256,
                nonce = ByteString(ByteArray(3) { 0x00 }), // Simple nonce
                userAuthenticationRequired = false, // Set based on requirements
                userAuthenticationTimeout = 0,
                validFrom = null,
                validUntil = null
            ),
            dsKey = dsKey,
            signedAt = signedAt,
            validFrom = validFrom,
            validUntil = validUntil,
            expectedUpdate = null,
            domain = "mdoc",
            randomProvider = Random.Default,
            fieldOverrides = fieldOverrides
        )

        // Mark document as provisioned
        document.edit { editor ->
            editor.provisioned = true
        }

        return@withContext document
    }
}
