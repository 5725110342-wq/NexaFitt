package com.ut.nexafit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.Usuario

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    onBack: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var nombre by remember { mutableStateOf("") }
    var correo by remember { mutableStateOf("") }
    var estadoMembresia by remember { mutableStateOf(false) }
    var isLoading by remember { mutableStateOf(true) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    // Cargar datos actuales del usuario desde Firestore
    LaunchedEffect(Unit) {
        if (currentUser != null) {
            db.collection("usuarios").document(currentUser.uid)
                .get()
                .addOnSuccessListener { document ->
                    if (document.exists()) {
                        val usuario = document.toObject(Usuario::class.java)
                        nombre = usuario?.nombre ?: ""
                        correo = usuario?.correo ?: ""
                        estadoMembresia = usuario?.estadoMembresia ?: false
                    }
                    isLoading = false
                }
                .addOnFailureListener {
                    isLoading = false
                }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Mi Perfil") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("← Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator()
            } else {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre completo") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = correo,
                        onValueChange = {},
                        enabled = false, // El correo es fijo por seguridad
                        label = { Text("Correo electrónico") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = if (estadoMembresia) "Activa" else "Inactiva",
                        onValueChange = {},
                        enabled = false,
                        label = { Text("Estado de Membresía") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    if (mensaje != null) {
                        Text(
                            text = mensaje!!,
                            color = MaterialTheme.colorScheme.primary,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (currentUser != null) {
                                val updates = mapOf("nombre" to nombre)
                                db.collection("usuarios").document(currentUser.uid)
                                    .update(updates)
                                    .addOnSuccessListener {
                                        mensaje = "¡Perfil actualizado con éxito!"
                                    }
                                    .addOnFailureListener { e ->
                                        mensaje = "Error al actualizar: ${e.localizedMessage}"
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Guardar Cambios")
                    }

                    OutlinedButton(
                        onClick = {
                            if (currentUser?.email != null) {
                                auth.sendPasswordResetEmail(currentUser.email!!)
                                    .addOnSuccessListener {
                                        mensaje = "Correo de cambio de contraseña enviado."
                                    }
                                    .addOnFailureListener { e ->
                                        mensaje = "Error: ${e.localizedMessage}"
                                    }
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Cambiar Contraseña")
                    }
                }
            }
        }
    }
}