package com.ut.nexafit.model

data class EjercicioItem(
    val nombre: String = "",
    val series: String = "",
    val repeticiones: String = ""
)

data class RutinaAsignada(
    val uidSocio: String = "",
    val nombreSocio: String = "",
    val entrenadorNombre: String = "",
    val entrenadorCorreo: String = "",
    val titulo: String = "",
    val descripcion: String = "",
    val ejercicios: List<EjercicioItem> = emptyList(),
    val actualizadaEn: Long = 0L
)