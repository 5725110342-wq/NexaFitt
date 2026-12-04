package com.ut.nexafit

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import com.google.firebase.auth.FirebaseAuth
import com.ut.nexafit.ui.screens.AsistenciasScreen
import com.ut.nexafit.ui.screens.EntrenadoresScreen
import com.ut.nexafit.ui.screens.LoginScreen
import com.ut.nexafit.ui.screens.MemberDashboardScreen
import com.ut.nexafit.ui.screens.ProfileScreen
import com.ut.nexafit.ui.screens.RecepcionScreen
import com.ut.nexafit.ui.screens.RegisterScreen
import com.ut.nexafit.ui.screens.RutinasScreen
import com.ut.nexafit.ui.screens.TiendaScreen
import com.ut.nexafit.viewmodel.AuthViewModel

class MainActivity : ComponentActivity() {

    private val authViewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface {
                    val auth = remember { FirebaseAuth.getInstance() }
                    var currentScreen by remember {
                        mutableStateOf(if (auth.currentUser != null) "dashboard" else "login")
                    }

                    when (currentScreen) {
                        "login" -> LoginScreen(
                            authViewModel = authViewModel,
                            onLoginSuccess = {
                                currentScreen = "dashboard"
                            },
                            onNavigateToRegister = {
                                currentScreen = "register"
                            }
                        )
                        "register" -> RegisterScreen(
                            authViewModel = authViewModel,
                            onRegisterSuccess = {
                                currentScreen = "login"
                            },
                            onBackToLogin = {
                                currentScreen = "login"
                            }
                        )
                        "dashboard" -> key(auth.currentUser?.uid) {
                            MemberDashboardScreen(
                                onNavigateToRutinas = {
                                    currentScreen = "rutinas"
                                },
                                onNavigateToEntrenadores = {
                                    currentScreen = "entrenadores"
                                },
                                onNavigateToProfile = {
                                    currentScreen = "profile"
                                },
                                onNavigateToAsistencias = {
                                    currentScreen = "asistencias"
                                },
                                onNavigateToRecepcion = {
                                    currentScreen = "recepcion"
                                },
                                onNavigateToTienda = {
                                    currentScreen = "tienda"
                                },
                                onLogout = {
                                    currentScreen = "login"
                                }
                            )
                        }
                        "rutinas" -> RutinasScreen(
                            onBack = {
                                currentScreen = "dashboard"
                            }
                        )
                        "entrenadores" -> EntrenadoresScreen(
                            onBack = {
                                currentScreen = "dashboard"
                            }
                        )
                        "profile" -> ProfileScreen(
                            onBack = {
                                currentScreen = "dashboard"
                            }
                        )
                        "asistencias" -> AsistenciasScreen(
                            onBack = {
                                currentScreen = "dashboard"
                            }
                        )
                        "recepcion" -> RecepcionScreen(
                            onBack = {
                                currentScreen = "dashboard"
                            },
                            onLogout = {
                                currentScreen = "login"
                            }
                        )
                        "tienda" -> TiendaScreen(
                            onBack = {
                                currentScreen = "dashboard"
                            }
                        )
                    }
                }
            }
        }
    }
}