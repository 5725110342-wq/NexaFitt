package com.ut.nexafit.model

data class Usuario(
    val uid: String = "",
    val nombre: String = "",
    val correo: String = "",
    val estadoMembresia: Boolean = true,
    val qrCodeToken: String = "",
    val rol: String = "socio", // "socio" o "entrenador"
    val fechaVencimiento: Long = 0L
)