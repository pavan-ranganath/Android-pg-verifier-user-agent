package com.entradags.entradaverifieruseragent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.credentials.DigitalCredential
import androidx.credentials.ExperimentalDigitalCredentialApi
import androidx.credentials.GetCredentialRequest
import androidx.credentials.GetDigitalCredentialOption
import androidx.credentials.exceptions.*
import com.entradags.entradaverifieruseragent.ui.theme.EntradaVerifierUserAgentTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Screen for requesting credentials using OpenID4VP protocol
 *
 * This is a simple, self-contained screen that:
 * 1. Shows a button to request credential
 * 2. Calls Credential Manager API directly (no complex layers)
 * 3. Displays the result or error
 *
 * @param onBackClick Callback for back button navigation
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalDigitalCredentialApi::class)
@Composable
fun OpenID4VPScreen(onBackClick: () -> Unit = {}) {
    // Get the Android context (needed for Credential Manager)
    val context = LocalContext.current

    // Simple state variables to track UI
    var isLoading by remember { mutableStateOf(false) }
    var credentialResult by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    EntradaVerifierUserAgentTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("OpenID4VP Protocol") },
                    navigationIcon = {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                )
            }
        ) { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Title and description
                Text(
                    text = "OpenID4VP v1 (Unsigned)",
                    style = MaterialTheme.typography.headlineSmall
                )

                Text(
                    text = "This protocol is recommended for most use cases. " +
                            "It requests an mDL credential from Google Wallet or compatible apps.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Request button (only show when not loading)
                if (!isLoading) {
                    Button(
                        onClick = {
                            // Launch coroutine to make async API call
                            CoroutineScope(Dispatchers.Main).launch {
                                isLoading = true
                                credentialResult = null
                                errorMessage = null

                                try {
                                    // STEP 1: Build the JSON request using our helper
                                    val requestJson = OpenID4VPRequestBuilder.buildRequest()
                                    Log.d("OpenID4VP", "Request JSON: $requestJson")

                                    // STEP 2: Create Credential Manager
                                    val credentialManager = CredentialManager.create(context)

                                    // STEP 3: Create digital credential option with our JSON
                                    val digitalOption = GetDigitalCredentialOption(requestJson)

                                    // STEP 4: Create credential request
                                    val credRequest = GetCredentialRequest(listOf(digitalOption))

                                    // STEP 5: Request credential from wallet
                                    // This will show the system UI for user to select and approve
                                    val response = credentialManager.getCredential(
                                        context = context,
                                        request = credRequest
                                    )

                                    // STEP 6: Extract the credential from response
                                    val credential = response.credential as DigitalCredential
                                    credentialResult = credential.credentialJson
                                    Log.d("OpenID4VP", "Success! Credential: $credentialResult")

                                } catch (e: GetCredentialCancellationException) {
                                    // User cancelled the request
                                    errorMessage = "Request cancelled by user"
                                    Log.d("OpenID4VP", "User cancelled")

                                } catch (e: NoCredentialException) {
                                    // No credential found in wallet
                                    errorMessage = "No mDL credential found in wallet. " +
                                            "Please add one in Google Wallet first."
                                    Log.w("OpenID4VP", "No credential found")

                                } catch (e: GetCredentialInterruptedException) {
                                    // Request was interrupted (retry-able)
                                    errorMessage = "Request interrupted: ${e.message}"
                                    Log.w("OpenID4VP", "Request interrupted", e)

                                } catch (e: GetCredentialException) {
                                    // Other credential errors
                                    errorMessage = "Credential error: ${e.message}"
                                    Log.e("OpenID4VP", "Credential error", e)

                                } catch (e: Exception) {
                                    // Unexpected errors
                                    errorMessage = "Unexpected error: ${e.message}"
                                    Log.e("OpenID4VP", "Unexpected error", e)

                                } finally {
                                    isLoading = false
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Request mDL Credential")
                    }
                }

                // Loading indicator
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.padding(32.dp))
                    Text(
                        text = "Requesting credential from wallet...",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Error display
                errorMessage?.let { error ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Error",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = { errorMessage = null },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.error
                                )
                            ) {
                                Text("Dismiss")
                            }
                        }
                    }
                }

                // Success display
                credentialResult?.let { result ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Credential Received!",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Raw credential response:",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                color = MaterialTheme.colorScheme.surface,
                                tonalElevation = 2.dp
                            ) {
                                Text(
                                    text = result,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        val clip = ClipData.newPlainText("Credential Data", result)
                                        clipboard.setPrimaryClip(clip)
                                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Copy")
                                }
                                Button(
                                    onClick = { credentialResult = null },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Request Again")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
