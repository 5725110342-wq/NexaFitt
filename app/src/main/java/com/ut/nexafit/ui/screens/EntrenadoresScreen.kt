package com.ut.nexafit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.EjercicioItem
import com.ut.nexafit.model.RutinaAsignada
import com.ut.nexafit.model.Usuario

private data class CoachBase(
    val nombre: String,
    val correo: String,
    val especialidad: String,
    val horario: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntrenadoresScreen(
    onBack: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var usuarioActual by remember { mutableStateOf<Usuario?>(null) }
    var entrenadoresFirestore by remember { mutableStateOf<List<Usuario>>(emptyList()) }
    var socios by remember { mutableStateOf<List<Usuario>>(emptyList()) }
    var socioSeleccionado by remember { mutableStateOf<Usuario?>(null) }
    var cargando by remember { mutableStateOf(true) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    // Campos para que el entrenador asigne rutina
    var tituloRutina by remember { mutableStateOf("") }
    var descripcionRutina by remember { mutableStateOf("") }
    var ejercicioNombre by remember { mutableStateOf("") }
    var ejercicioSeries by remember { mutableStateOf("4") }
    var ejercicioReps by remember { mutableStateOf("12 reps") }
    var borradorEjercicios by remember { mutableStateOf<List<EjercicioItem>>(emptyList()) }

    val coachesBase = remember {
        listOf(
            CoachBase("Carlos Mendoza", "carlos.coach@nexafit.app", "Fuerza e Hipertrofia", "Lun - Vie • 07:00 - 13:00"),
            CoachBase("Valeria Ríos", "valeria.coach@nexafit.app", "Acondicionamiento y Glúteo", "Lun - Vie • 14:00 - 20:00"),
            CoachBase("Diego Navarro", "diego.coach@nexafit.app", "Funcional y Movilidad", "Mar - Sáb • 09:00 - 15:00")
        )
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            cargando = false
            return@LaunchedEffect
        }

        db.collection("usuarios").document(currentUser.uid).get()
            .addOnSuccessListener { doc ->
                val actual = doc.toObject(Usuario::class.java)?.copy(uid = doc.id)
                usuarioActual = actual

                if (actual?.rol == "entrenador") {
                    db.collection("usuarios")
                        .whereEqualTo("rol", "socio")
                        .get()
                        .addOnSuccessListener { snap ->
                            val listaSocios = snap.documents.mapNotNull { d ->
                                d.toObject(Usuario::class.java)?.copy(uid = d.id)
                            }
                            socios = listaSocios
                            if (socioSeleccionado == null) {
                                socioSeleccionado = listaSocios.firstOrNull()
                            }
                            cargando = false
                        }
                        .addOnFailureListener { cargando = false }
                } else {
                    db.collection("usuarios")
                        .whereEqualTo("rol", "entrenador")
                        .get()
                        .addOnSuccessListener { snap ->
                            entrenadoresFirestore = snap.documents.mapNotNull { d ->
                                d.toObject(Usuario::class.java)?.copy(uid = d.id)
                            }
                            cargando = false
                        }
                        .addOnFailureListener { cargando = false }
                }
            }
            .addOnFailureListener { cargando = false }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (usuarioActual?.rol == "entrenador") "Asignar Rutinas"
                        else "Entrenadores NexaFit"
                    )
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("← Volver")
                    }
                }
            )
        }
    ) { paddingValues ->
        if (cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            if (mensaje != null) {
                Text(
                    text = mensaje!!,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(bottom = 12.dp)
                )
            }

            if (usuarioActual?.rol == "entrenador") {
                Text("Selecciona un socio:", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(8.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        if (socios.isEmpty()) {
                            Text(
                                text = "No hay socios registrados aún.",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                socios.forEach { socio ->
                                    val esElegido = socioSeleccionado?.uid == socio.uid
                                    FilterChip(
                                        selected = esElegido,
                                        onClick = {
                                            socioSeleccionado = socio
                                            mensaje = null
                                        },
                                        label = { Text("${socio.nombre.ifEmpty { "Socio" }} (${socio.correo})") },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        OutlinedTextField(
                            value = tituloRutina,
                            onValueChange = { tituloRutina = it },
                            label = { Text("Título de la rutina (ej. Rutina Fuerza A)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = descripcionRutina,
                            onValueChange = { descripcionRutina = it },
                            label = { Text("Objetivo o indicaciones") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Text("Agregar ejercicio", style = MaterialTheme.typography.titleSmall)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = ejercicioNombre,
                            onValueChange = { ejercicioNombre = it },
                            label = { Text("Nombre del ejercicio") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = ejercicioSeries,
                                onValueChange = { ejercicioSeries = it },
                                label = { Text("Series") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ejercicioReps,
                                onValueChange = { ejercicioReps = it },
                                label = { Text("Repeticiones") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = {
                                if (ejercicioNombre.isNotBlank()) {
                                    borradorEjercicios = borradorEjercicios + EjercicioItem(
                                        nombre = ejercicioNombre.trim(),
                                        series = ejercicioSeries.trim().ifEmpty { "3" },
                                        repeticiones = ejercicioReps.trim().ifEmpty { "12 reps" }
                                    )
                                    ejercicioNombre = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("+ Añadir ejercicio a la rutina")
                        }
                    }

                    items(borradorEjercicios) { ej ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${ej.nombre} (${ej.series} series)", fontWeight = FontWeight.Medium)
                                Text(ej.repeticiones, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(
                            onClick = {
                                val targetSocio = socioSeleccionado
                                if (targetSocio == null) {
                                    mensaje = "Selecciona un socio primero."
                                    return@Button
                                }
                                if (tituloRutina.isBlank() || borradorEjercicios.isEmpty()) {
                                    mensaje = "Agrega un título y al menos un ejercicio."
                                    return@Button
                                }

                                val docIdSocio = targetSocio.uid.ifEmpty { targetSocio.correo }
                                val rutina = RutinaAsignada(
                                    uidSocio = docIdSocio,
                                    nombreSocio = targetSocio.nombre,
                                    entrenadorNombre = usuarioActual?.nombre ?: "Entrenador",
                                    entrenadorCorreo = usuarioActual?.correo ?: (currentUser?.email ?: ""),
                                    titulo = tituloRutina.trim(),
                                    descripcion = descripcionRutina.trim().ifEmpty { "Rutina personalizada asignada por coach." },
                                    ejercicios = borradorEjercicios,
                                    actualizadaEn = System.currentTimeMillis()
                                )

                                db.collection("rutinas").document(docIdSocio)
                                    .set(rutina)
                                    .addOnSuccessListener {
                                        mensaje = "Rutina '${rutina.titulo}' asignada a ${targetSocio.nombre}."
                                        tituloRutina = ""
                                        descripcionRutina = ""
                                        borradorEjercicios = emptyList()
                                    }
                                    .addOnFailureListener {
                                        mensaje = "Error al guardar rutina en Firestore."
                                    }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Guardar y Asignar Rutina")
                        }
                    }
                }
            } else {
                Text(
                    text = "Entrenadores disponibles",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Solicita seguimiento o consulta quién asigna tus rutinas.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (entrenadoresFirestore.isNotEmpty()) {
                        items(entrenadoresFirestore) { coach ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = coach.nombre.ifEmpty { "Entrenador" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = coach.correo,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            if (currentUser != null) {
                                                val solRef = db.collection("solicitudes_entrenamiento").document()
                                                solRef.set(
                                                    mapOf(
                                                        "id" to solRef.id,
                                                        "uidSocio" to currentUser.uid,
                                                        "correoSocio" to (currentUser.email ?: ""),
                                                        "correoEntrenador" to coach.correo,
                                                        "nombreEntrenador" to coach.nombre,
                                                        "estado" to "pendiente",
                                                        "fecha" to System.currentTimeMillis()
                                                    )
                                                ).addOnSuccessListener {
                                                    mensaje = "Solicitud enviada a ${coach.nombre.ifEmpty { coach.correo }}."
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Solicitar Entrenamiento")
                                    }
                                }
                            }
                        }
                    } else {
                        items(coachesBase) { coach ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(
                                        text = coach.nombre,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${coach.especialidad} • ${coach.horario}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = {
                                            if (currentUser != null) {
                                                val solRef = db.collection("solicitudes_entrenamiento").document()
                                                solRef.set(
                                                    mapOf(
                                                        "id" to solRef.id,
                                                        "uidSocio" to currentUser.uid,
                                                        "correoSocio" to (currentUser.email ?: ""),
                                                        "correoEntrenador" to coach.correo,
                                                        "nombreEntrenador" to coach.nombre,
                                                        "estado" to "pendiente",
                                                        "fecha" to System.currentTimeMillis()
                                                    )
                                                ).addOnSuccessListener {
                                                    mensaje = "Solicitud enviada a ${coach.nombre}."
                                                }
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("Solicitar Entrenamiento")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}