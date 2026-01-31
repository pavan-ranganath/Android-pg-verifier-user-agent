package com.entradags.entradaverifieruseragent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.entradags.entradaverifieruseragent.ui.theme.EntradaVerifierUserAgentTheme

/**
 * Main Activity - Entry point of the app
 *
 * Shows a simple main screen with 2 buttons:
 * - Button 1: Navigate to OpenID4VP protocol screen
 * - Button 2: Navigate to ISO mDL protocol screen
 *
 * No complex architecture - just simple navigation!
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            EntradaVerifierUserAgentTheme {
                // Set up navigation
                AppNavigation()
            }
        }
    }
}

/**
 * Simple navigation setup
 * Routes:
 * - "main" -> Main screen with 2 buttons
 * - "openid4vp" -> OpenID4VP screen
 * - "isomdl" -> ISO mDL screen
 */
@Composable
fun AppNavigation() {
    // Create navigation controller
    val navController = rememberNavController()

    // Set up navigation graph
    NavHost(navController = navController, startDestination = "main") {
        // Main screen - shows 2 buttons
        composable("main") {
            MainScreen(
                onOpenID4VPClick = { navController.navigate("openid4vp") },
                onIsoMdlClick = { navController.navigate("isomdl") }
            )
        }

        // OpenID4VP protocol screen
        composable("openid4vp") {
            OpenID4VPScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        // ISO mDL protocol screen
        composable("isomdl") {
            IsoMdlScreen(
                onBackClick = { navController.popBackStack() }
            )
        }
    }
}

/**
 * Main screen with 2 navigation buttons
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    onOpenID4VPClick: () -> Unit,
    onIsoMdlClick: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("mDL Verifier") },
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
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Title
            Text(
                text = "Choose Protocol",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Subtitle
            Text(
                text = "Select which protocol to use for requesting mDL credentials",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Button 1: OpenID4VP
            ElevatedButton(
                onClick = onOpenID4VPClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "OpenID4VP Protocol",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Recommended for most cases",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Button 2: ISO mDL
            ElevatedButton(
                onClick = onIsoMdlClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(80.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "org-iso-mdoc Protocol",
                        style = MaterialTheme.typography.titleLarge
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Direct mDL standard",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))

            // Info text
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Text(
                    text = "Both protocols request the same mDL credential data (name and age) " +
                            "but use different communication standards.",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
