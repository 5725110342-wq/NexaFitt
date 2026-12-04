package com.ut.nexafit.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.Usuario
import com.ut.nexafit.ui.utils.generarCodigoQR
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

@Composable
fun MemberDashboardScreen(
    onNavigateToRutinas: () -> Unit,
    onNavigateToEntrenadores: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToAsistencias: () -> Unit,
    onNavigateToRecepcion: () -> Unit,
    onNavigateToTienda: () -> Unit,
    onLogout: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var usuario by remember { mutableStateOf<Usuario?>(null) }
    var isLoading by remember { mutableStateOf(true) }
    var ahoraMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val treintDiasMs = TimeUnit.DAYS.toMillis(30)

    LaunchedEffect(usuario?.rol) {
        if (usuario?.rol == "recepcion") {
            onNavigateToRecepcion()
        }
    }

    fun cargarUsuario() {
        ahoraMs = System.currentTimeMillis()
        if (currentUser != null) {
            db.collection("usuarios")
                .document(currentUser.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val u = document.toObject(Usuario::class.java)
                        if (u != null) {
                            val actualMs = System.currentTimeMillis()
                            ahoraMs = actualMs
                            if (u.rol != "recepcion") {
                                // Si es cuenta nueva sin fecha asignada aún, se inicializa
                                if (u.fechaVencimiento == 0L) {
                                    val nuevaFecha = actualMs + treintDiasMs
                                    db.collection("usuarios").document(currentUser.uid)
                                        .update(
                                            mapOf(
                                                "fechaVencimiento" to nuevaFecha,
                                                "estadoMembresia" to true
                                            )
                                        )
                                    usuario = u.copy(fechaVencimiento = nuevaFecha, estadoMembresia = true)
                                } else {
                                    val estaVencida = actualMs > u.fechaVencimiento
                                    if (estaVencida && u.estadoMembresia) {
                                        db.collection("usuarios").document(currentUser.uid)
                                            .update("estadoMembresia", false)
                                        usuario = u.copy(estadoMembresia = false)
                                    } else {
                                        usuario = u
                                    }
                                }
                            } else {
                                usuario = u
                            }
                        }
                    }
                    isLoading = false
                }
                .addOnFailureListener {
                    isLoading = false
                }
        } else {
            isLoading = false
        }
    }

    LaunchedEffect(Unit) {
        cargarUsuario()
    }

    val fechaVencMs = usuario?.fechaVencimiento ?: 0L
    val diferenciaMs = fechaVencMs - ahoraMs
    val diasRestantes = if (diferenciaMs > 0) {
        ceil(diferenciaMs.toDouble() / TimeUnit.DAYS.toMillis(1)).toLong()
    } else {
        0L
    }
    val membresiaVigente = (usuario?.estadoMembresia == true) && (fechaVencMs > ahoraMs)
    val formatoFecha = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading || usuario?.rol == "recepcion") {
                CircularProgressIndicator()
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = "¡Bienvenido, ${usuario?.nombre ?: "Socio"}!",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Correo: ${usuario?.correo ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Tarjeta de Estado y Vencimiento de Membresía (SOLO LECTURA)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Estado de Membresía",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (membresiaVigente) "Activa" else "Vencida",
                                style = MaterialTheme.typography.headlineSmall,
                                color = if (membresiaVigente) Color(0xFF1B8A3E) else MaterialTheme.colorScheme.error
                            )
                            if (fechaVencMs > 0L) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (membresiaVigente) {
                                        "Vence el ${formatoFecha.format(Date(fechaVencMs))} ($diasRestantes días restantes)"
                                    } else {
                                        "Venció el ${formatoFecha.format(Date(fechaVencMs))} — Acude a recepción para renovar"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Tarjeta con el Código QR Real y Escaneable
                    Card(
                        modifier = Modifier
                            .size(200.dp)
                            .padding(8.dp),
                        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val token = usuario?.qrCodeToken ?: ""
                            val qrBitmap = remember(token) {
                                if (token.isNotEmpty()) generarCodigoQR(token) else null
                            }

                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap,
                                    contentDescription = "Código QR de acceso",
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "Generando QR...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    Button(
                        onClick = onNavigateToRutinas,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Ver Rutina Asignada")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onNavigateToEntrenadores,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Entrenadores")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onNavigateToTienda,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tienda de Suplementos y Ropa")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onNavigateToAsistencias,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Historial de Asistencias")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = onNavigateToProfile,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Editar Perfil")
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = {
                            auth.signOut()
                            onLogout()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cerrar Sesión")
                    }
                }
            }
        }
    }
}