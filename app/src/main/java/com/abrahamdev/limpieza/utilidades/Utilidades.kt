package com.abrahamdev.limpieza.utilidades

import java.util.Calendar
import java.util.Date
import java.util.Locale

fun redondear(valor: Double, decimales: Int): Double {
    val factor = Math.pow(10.0, decimales.toDouble())
    return Math.round(valor * factor) / factor
}

// 5.0 -> "5"   0.7 -> "0.7"   2.250 -> "2.25"
fun Double.formatoCantidad(): String =
    if (this % 1.0 == 0.0) toLong().toString()
    else "%.3f".format(Locale.US, this).trimEnd('0').trimEnd('.')

// Acepta "0.7" y "0,7"
fun String.parseDecimal(): Double? = trim().replace(',', '.').toDoubleOrNull()

// diasAtras = 0 -> hoy a las 00:00; 6 -> hace 6 días a las 00:00
fun inicioDelDia(diasAtras: Int): Date = Calendar.getInstance().apply {
    add(Calendar.DAY_OF_YEAR, -diasAtras)
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}.time