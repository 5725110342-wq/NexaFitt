package com.ut.nexafit.viewmodel

import androidx.lifecycle.ViewModel
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.ut.nexafit.model.Usuario
import java.util.UUID

class AuthViewModel : ViewModel() {

    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()

    fun registrarUsuario(
        nombre: String,
        correo: String,
        pass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.createUserWithEmailAndPassword(correo, pass)
            .addOnSuccessListener { result ->
                val uid = result.user?.uid ?: ""
                val qrToken = "NEXAFIT-" + UUID.randomUUID().toString().take(8).uppercase()

                val nuevoUsuario = Usuario(
                    uid = uid,
                    nombre = nombre,
                    correo = correo,
                    estadoMembresia = true,
                    qrCodeToken = qrToken,
                    rol = "socio"
                )

                db.collection("usuarios").document(uid)
                    .set(nuevoUsuario)
                    .addOnSuccessListener { onSuccess() }
                    .addOnFailureListener { e -> onError(e.localizedMessage ?: "Error al guardar en base de datos") }
            }
            .addOnFailureListener { e -> onError(e.localizedMessage ?: "Error al registrar cuenta") }
    }

    fun iniciarSesion(
        correo: String,
        pass: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        auth.signInWithEmailAndPassword(correo, pass)
            .addOnSuccessListener { onSuccess() }
            .addOnFailureListener { e -> onError(e.localizedMessage ?: "Credenciales incorrectas") }
    }
}