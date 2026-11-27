package com.abrahamdev.limpieza.servicios

import com.google.firebase.auth.FirebaseAuth

class AuthService {

    private val auth = FirebaseAuth.getInstance()

    fun asegurarSesion(
        alListo: () -> Unit,
        alError: (Exception) -> Unit
    ) {
        if (auth.currentUser != null) {
            alListo()
            return
        }
        auth.signInAnonymously()
            .addOnSuccessListener { alListo() }
            .addOnFailureListener { alError(it) }
    }
}