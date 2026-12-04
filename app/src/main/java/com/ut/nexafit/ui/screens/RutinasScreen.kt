package com.ut.nexafit.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.EjercicioItem
import com.ut.nexafit.model.RutinaAsignada
import java.util.Calendar

private data class RutinaDia(
    val titulo: String,
    val descripcion: String,
    val ejercicios: List<EjercicioItem>
)

private fun obtenerRutinaPorDia(diaSemana: Int): RutinaDia {
    return when (diaSemana) {
        Calendar.MONDAY -> RutinaDia(
            "Rutina A: Pecho y Hombros",
            "Enfocada en hipertrofia y fuerza superior.",
            listOf(
                EjercicioItem("Press de Banca", "4", "10 - 12 reps"),
                EjercicioItem("Aperturas con Mancuernas", "3", "12 reps"),
                EjercicioItem("Press Militar con Barra", "4", "10 reps"),
                EjercicioItem("Elevaciones Laterales", "4", "15 reps"),
                EjercicioItem("Extensiones de Tríceps", "3", "12 - 15 reps")
            )
        )
        Calendar.WEDNESDAY -> RutinaDia(
            "Rutina B: Pierna y Glúteos",
            "Enfocada en desarrollo de tren inferior.",
            listOf(
                EjercicioItem("Sentadilla Libre", "4", "8 - 10 reps"),
                EjercicioItem("Prensa de Piernas", "3", "12 reps"),
                EjercicioItem("Extensiones de Cuádriceps", "3", "15 reps"),
                EjercicioItem("Curl de Isquiotibiales", "3", "12 reps"),
                EjercicioItem("Elevación de Talones", "4", "15 - 20 reps")
            )
        )
        Calendar.FRIDAY -> RutinaDia(
            "Rutina C: Espalda y Bíceps",
            "Enfocada en amplitud y fuerza de tracción.",
            listOf(
                EjercicioItem("Jalón al Pecho", "4", "10 - 12 reps"),
                EjercicioItem("Remo con Barra", "4", "10 reps"),
                EjercicioItem("Remo en Polea Baja", "3", "12 reps"),
                EjercicioItem("Curl con Barra Z", "3", "10 - 12 reps"),
                EjercicioItem("Curl Martillo", "3", "12 reps")
            )
        )
        else -> RutinaDia(
            "Día de Descanso / Cardio",
            "Recuperación muscular o 30 min de cardio suave.",
            listOf(
                EjercicioItem("Caminata o Elíptica", "1", "30 mins"),
                EjercicioItem("Estiramientos y Movilidad", "1", "15 mins")
            )
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RutinasScreen(
    onBack: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseFirestore.getInstance()
    val currentUser = auth.currentUser

    var rutinaPersonalizada by remember { mutableStateOf<RutinaAsignada?>(null) }
    var modoVista by remember { mutableStateOf("auto") } // "asignada" o "dia"

    val diaHoy = remember { Calendar.getInstance().get(Calendar.DAY_OF_WEEK) }
    var diaConsultado by remember { mutableIntStateOf(diaHoy) }

    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            db.collection("rutinas").document(currentUser.uid).get()
                .addOnSuccessListener { doc ->
                    if (doc.exists()) {
                        val asignada = doc.toObject(RutinaAsignada::class.java)
                        if (asignada != null && asignada.ejercicios.isNotEmpty()) {
                            rutinaPersonalizada = asignada
                            modoVista = "asignada"
                        }
                    }
                }
        }
    }

    val rutinaDia = remember(diaConsultado) { obtenerRutinaPorDia(diaConsultado) }

    val usandoAsignada = modoVista == "asignada" && rutinaPersonalizada != null
    val tituloMostrado = if (usandoAsignada) {
        rutinaPersonalizada!!.titulo
    } else {
        rutinaDia.titulo
    }
    val subtituloMostrado = if (usandoAsignada) {
        val coach = rutinaPersonalizada!!.entrenadorNombre.ifEmpty { rutinaPersonalizada!!.entrenadorCorreo }
        "${rutinaPersonalizada!!.descripcion} • Coach: $coach"
    } else {
        rutinaDia.descripcion
    }
    val listaEjercicios = if (usandoAsignada) {
        rutinaPersonalizada!!.ejercicios
    } else {
        rutinaDia.ejercicios
    }

    val diasOpciones = listOf(
        Calendar.MONDAY to "Lun",
        Calendar.TUESDAY to "Mar",
        Calendar.WEDNESDAY to "Mié",
        Calendar.THURSDAY to "Jue",
        Calendar.FRIDAY to "Vie",
        Calendar.SATURDAY to "Sáb",
        Calendar.SUNDAY to "Dom"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rutinas NexaFit") },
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
                .padding(16.dp)
        ) {
            // Selector entre Rutina por Día (libre) y Rutina Asignada por Coach
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                FilterChip(
                    selected = !usandoAsignada,
                    onClick = { modoVista = "dia" },
                    label = { Text("Por Día (Libre)") }
                )
                FilterChip(
                    selected = usandoAsignada,
                    onClick = {
                        if (rutinaPersonalizada != null) {
                            modoVista = "asignada"
                        }
                    },
                    enabled = rutinaPersonalizada != null,
                    label = {
                        Text(
                            if (rutinaPersonalizada != null) "Asignada por Coach"
                            else "Sin rutina de coach"
                        )
                    }
                )
            }

            if (!usandoAsignada) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    diasOpciones.forEach { (diaConst, etiqueta) ->
                        FilterChip(
                            selected = diaConsultado == diaConst,
                            onClick = { diaConsultado = diaConst },
                            label = { Text(etiqueta) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = tituloMostrado,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtituloMostrado,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Ejercicios",
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(listaEjercicios) { ejercicio ->
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = ejercicio.nombre,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    text = "Series: ${ejercicio.series}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = ejercicio.repeticiones,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}