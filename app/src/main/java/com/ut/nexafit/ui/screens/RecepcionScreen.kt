package com.ut.nexafit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.Usuario
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.ceil

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecepcionScreen(
    onBack: () -> Unit,
    onLogout: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()

    var busqueda by remember { mutableStateOf("") }
    var socioEncontrado by remember { mutableStateOf<Usuario?>(null) }
    var docIdSocio by remember { mutableStateOf<String?>(null) }
    var mensajeEstado by remember { mutableStateOf<String?>(null) }
    var diasSeleccionados by remember { mutableIntStateOf(30) }
    var rolSeleccionado by remember { mutableStateOf("socio") }
    var buscando by remember { mutableStateOf(false) }

    val formatoFecha = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    fun buscarSocio() {
        val query = busqueda.trim()
        if (query.isEmpty()) return
        buscando = true
        mensajeEstado = null
        socioEncontrado = null

        // Busca primero por correo y si no encuentra, por qrCodeToken
        db.collection("usuarios")
            .whereEqualTo("correo", query)
            .get()
            .addOnSuccessListener { result ->
                if (!result.isEmpty) {
                    val doc = result.documents.first()
                    val u = doc.toObject(Usuario::class.java)
                    docIdSocio = doc.id
                    socioEncontrado = u
                    rolSeleccionado = u?.rol ?: "socio"
                    buscando = false
                } else {
                    db.collection("usuarios")
                        .whereEqualTo("qrCodeToken", query)
                        .get()
                        .addOnSuccessListener { qrResult ->
                            if (!qrResult.isEmpty) {
                                val doc = qrResult.documents.first()
                                val u = doc.toObject(Usuario::class.java)
                                docIdSocio = doc.id
                                socioEncontrado = u
                                rolSeleccionado = u?.rol ?: "socio"
                            } else {
                                mensajeEstado = "No se encontró ningún usuario con ese correo o QR."
                            }
                            buscando = false
                        }
                        .addOnFailureListener {
                            buscando = false
                            mensajeEstado = "Error al buscar usuario."
                        }
                }
            }
            .addOnFailureListener {
                buscando = false
                mensajeEstado = "Error de conexión con Firestore."
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Panel de Recepción") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("← Volver")
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            auth.signOut()
                            onLogout()
                        }
                    ) {
                        Text("Cerrar Sesión")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            OutlinedTextField(
                value = busqueda,
                onValueChange = { busqueda = it },
                label = { Text("Correo del socio o Token QR") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = { buscarSocio() },
                enabled = !buscando,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (buscando) "Buscando..." else "Validar / Buscar Socio")
            }

            if (mensajeEstado != null) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = mensajeEstado!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            socioEncontrado?.let { socio ->
                val ahora = System.currentTimeMillis()
                val vigente = socio.estadoMembresia && socio.fechaVencimiento > ahora
                val diasRest = if (socio.fechaVencimiento > ahora) {
                    ceil((socio.fechaVencimiento - ahora).toDouble() / TimeUnit.DAYS.toMillis(1)).toLong()
                } else {
                    0L
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(text = socio.nombre, style = MaterialTheme.typography.titleLarge)
                        Text(text = socio.correo, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "Rol actual: ${socio.rol}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (vigente) "ACCESO PERMITIDO ($diasRest días)" else "ACCESO DENEGADO (Vencida)",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (vigente) Color(0xFF1B8A3E) else MaterialTheme.colorScheme.error
                        )

                        if (socio.fechaVencimiento > 0L) {
                            Text(
                                text = "Vencimiento: ${formatoFecha.format(Date(socio.fechaVencimiento))}",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Registrar Pago / Renovar Membresía", style = MaterialTheme.typography.titleSmall)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            listOf(7, 15, 30).forEach { dias ->
                                FilterChip(
                                    selected = diasSeleccionados == dias,
                                    onClick = { diasSeleccionados = dias },
                                    label = { Text(if (dias == 30) "1 Mes (30d)" else "${dias}d") }
                                )
                            }
                        }

                        Button(
                            onClick = {
                                val id = docIdSocio ?: return@Button
                                val actual = System.currentTimeMillis()
                                val base = if (socio.fechaVencimiento > actual) socio.fechaVencimiento else actual
                                val nuevaFecha = base + TimeUnit.DAYS.toMillis(diasSeleccionados.toLong())

                                db.collection("usuarios").document(id)
                                    .update(
                                        mapOf(
                                            "fechaVencimiento" to nuevaFecha,
                                            "estadoMembresia" to true
                                        )
                                    )
                                    .addOnSuccessListener {
                                        mensajeEstado = "Pago registrado: +$diasSeleccionados días aplicados a ${socio.nombre}."
                                        buscarSocio()
                                    }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Aplicar Plan (+$diasSeleccionados días)")
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Asignar Rol de Usuario (Recepción)", style = MaterialTheme.typography.titleSmall)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(vertical = 8.dp)
                        ) {
                            listOf("socio", "entrenador").forEach { rolOp ->
                                FilterChip(
                                    selected = rolSeleccionado == rolOp,
                                    onClick = { rolSeleccionado = rolOp },
                                    label = { Text(rolOp.replaceFirstChar { it.uppercase() }) }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val id = docIdSocio ?: return@OutlinedButton
                                db.collection("usuarios").document(id)
                                    .update("rol", rolSeleccionado)
                                    .addOnSuccessListener {
                                        mensajeEstado = "Rol actualizado a '$rolSeleccionado' para ${socio.nombre}."
                                        buscarSocio()
                                    }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar Rol ($rolSeleccionado)")
                        }
                    }
                }
            }
        }
    }
}