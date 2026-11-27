
package com.abrahamdev.limpieza.utilidades

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.view.LayoutInflater
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import com.abrahamdev.limpieza.databinding.DialogVentaExitosaBinding

class DialogoOperacion(
    private val activity: AppCompatActivity,
    private val tituloProceso: String,
    private val descripcionProceso: String,
    private val tituloExito: String,
    private val descripcionExito: String
) {

    private val binding =
        DialogVentaExitosaBinding.inflate(activity.layoutInflater)

    private val dialog = AlertDialog.Builder(activity)
        .setView(binding.root)
        .setCancelable(false)
        .create()

    fun mostrar(): DialogoOperacion {
        binding.progressVenta.isVisible = true
        binding.animVentaExitosa.isVisible = false

        binding.txtEstadoVenta.text = tituloProceso
        binding.txtDescripcionVenta.text = descripcionProceso

        dialog.window?.setBackgroundDrawableResource(
            android.R.color.transparent
        )

        dialog.show()

        dialog.window?.setLayout(
            (activity.resources.displayMetrics.widthPixels * 0.85).toInt(),
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        )

        return this
    }

    fun mostrarExito(alTerminar: (() -> Unit)? = null) {
        binding.progressVenta.isVisible = false
        binding.animVentaExitosa.isVisible = true

        binding.txtEstadoVenta.text = tituloExito
        binding.txtDescripcionVenta.text = descripcionExito

        binding.animVentaExitosa.addAnimatorListener(
            object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (!activity.isFinishing && !activity.isDestroyed) {
                        dialog.dismiss()
                        alTerminar?.invoke()
                    }

                    binding.animVentaExitosa.removeAnimatorListener(this)
                }
            }
        )

        binding.animVentaExitosa.playAnimation()
    }

    fun cerrar() {
        if (dialog.isShowing) {
            dialog.dismiss()
        }
    }
}
