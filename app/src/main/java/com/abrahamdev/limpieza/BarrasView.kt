package com.abrahamdev.limpieza

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View

class BarrasView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : View(context, attrs) {

    private var datos: List<DiaVenta> = emptyList()

    private val pincelBarra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#2E7D32")
    }
    private val pincelTexto = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#757575")
        textSize = 11f * resources.displayMetrics.scaledDensity
        textAlign = Paint.Align.CENTER
    }

    fun setDatos(nuevos: List<DiaVenta>) {
        datos = nuevos
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (datos.isEmpty()) return

        val maximo = datos.maxOf { it.total }.takeIf { it > 0 } ?: 1.0
        val margenInferior = pincelTexto.textSize * 1.8f
        val base = height - margenInferior
        val anchoColumna = width.toFloat() / datos.size
        val grosor = anchoColumna * 0.6f
        val cadaN = if (datos.size > 10) 5 else 1   // con 30 días, una etiqueta cada 5

        datos.forEachIndexed { i, dia ->
            val centro = anchoColumna * i + anchoColumna / 2
            val alto = (dia.total / maximo * (base - 8f)).toFloat().coerceAtLeast(2f)
            canvas.drawRoundRect(
                RectF(centro - grosor / 2, base - alto, centro + grosor / 2, base),
                4f, 4f, pincelBarra
            )
            if (i % cadaN == 0) {
                canvas.drawText(dia.etiqueta, centro, height - margenInferior * 0.25f, pincelTexto)
            }
        }
    }
}