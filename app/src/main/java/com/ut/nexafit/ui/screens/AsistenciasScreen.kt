package com.ut.nexafit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import java.text.SimpleDateFormat
import java.util.*

data class RegistroAsistencia(
    val id: String = "",
    val fecha: String = "",
    val hora: String = "",
    val timestamp: Long = 0L
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenciasScreen(
    onBack: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var asistencias by remember { mutableStateOf<List<RegistroAsistencia>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    // Función para cargar el historial desde Firestore
    fun cargarAsistencias() {
        if (currentUser != null) {
            db.collection("usuarios").document(currentUser.uid)
                .collection("asistencias")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .get()
                .addOnSuccessListener { result ->
                    asistencias = result.documents.mapNotNull { doc ->
                        doc.toObject(RegistroAsistencia::class.java)?.copy(id = doc.id)
                    }
                    isLoading = false
                }
                .addOnFailureListener {
                    isLoading = false
                }
        }
    }

    LaunchedEffect(Unit) {
        cargarAsistencias()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Historial de Asistencias") },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("← Volver")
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
            // Botón para registrar asistencia (ideal para probar y demostrar el flujo)
            Button(
                onClick = {
                    if (currentUser != null) {
                        val ahora = Date()
                        val formatoFecha = SimpleDateFormat("dd/MM/yyyy", Locale.getDefault())
                        val formatoHora = SimpleDateFormat("hh:mm a", Locale.getDefault())

                        val nuevoRegistro = hashMapOf(
                            "fecha" to formatoFecha.format(ahora),
                            "hora" to formatoHora.format(ahora),
                            "timestamp" to System.currentTimeMillis()
                        )

                        db.collection("usuarios").document(currentUser.uid)
                            .collection("asistencias")
                            .add(nuevoRegistro)
                            .addOnSuccessListener {
                                mensaje = "Asistencia registrada"
                                cargarAsistencias()
                            }
                            .addOnFailureListener { e ->
                                mensaje = "Error: ${e.localizedMessage}"
                            }
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Registrar Entrada (Check-in)")
            }

            if (mensaje != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = mensaje!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            } else if (asistencias.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = "Aún no tienes asistencias registradas.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(asistencias) { item ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Acceso al Gimnasio",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Fecha: ${item.fecha}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                }
                                Text(
                                    text = item.hora,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}