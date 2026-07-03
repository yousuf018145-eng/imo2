package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.ImoViewModel
import com.example.ui.screens.ActiveCallScreen
import com.example.ui.screens.AddContactScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.MainScreen
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    
    private val viewModel: ImoViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                val navController = rememberNavController()
                val currentUser by viewModel.currentUser.collectAsState(initial = null)
                val activeCallState by viewModel.activeCallState.collectAsState()

                Box(modifier = Modifier.fillMaxSize()) {
                    // Central Navigation Host
                    NavHost(
                        navController = navController,
                        startDestination = if (currentUser == null) "auth" else "main"
                    ) {
                        composable("auth") {
                            AuthScreen(
                                viewModel = viewModel,
                                onAuthSuccess = {
                                    navController.navigate("main") {
                                        popUpTo("auth") { inclusive = true }
                                    }
                                }
                            )
                        }

                        composable("main") {
                            MainScreen(
                                viewModel = viewModel,
                                onNavigateToChat = { chatId ->
                                    navController.navigate("chat/$chatId")
                                },
                                onNavigateToAddContact = {
                                    navController.navigate("add_contact")
                                },
                                onNavigateToSettings = {
                                    // settings are integrated directly in MainScreen nested tabs
                                }
                            )
                        }

                        composable(
                            route = "chat/{chatId}",
                            arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                        ) { backStackEntry ->
                            val chatId = backStackEntry.arguments?.getString("chatId") ?: ""
                            ChatDetailScreen(
                                chatId = chatId,
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable("add_contact") {
                            AddContactScreen(
                                viewModel = viewModel,
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }
                    }

                    // Global Video and Voice Call Overlay
                    if (activeCallState != null) {
                        ActiveCallScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
