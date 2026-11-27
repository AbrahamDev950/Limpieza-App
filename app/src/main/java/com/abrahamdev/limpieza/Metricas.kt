package com.abrahamdev.limpieza

import com.abrahamdev.limpieza.modelos.Producto
import com.abrahamdev.limpieza.utilidades.redondear
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class LineaVenta(
    val productoId: String,
    val nombre: String,
    val unidad: String,
    val cantidad: Double,
    val precioCompra: Double = 0.0,
    val subtotal: Double
)

data class VentaResumen(
    val fecha: Date,
    val total: Double,
    val lineas: List<LineaVenta>
)

data class ProductoVendido(
    val nombre: String,
    val unidad: String,
    val cantidad: Double,
    val ingresos: Double
)

data class DiaVenta(val etiqueta: String, val total: Double)

data class Metricas(
    val total: Double,
    val gananciaNeta: Double,
    val margenGanancia: Double,
    val numVentas: Int,
    val ticketPromedio: Double,
    val porDia: List<DiaVenta>,
    val topProductos: List<ProductoVendido>
)

fun calcularMetricas(
    ventas: List<VentaResumen>,
    desde: Date,
    dias: Int,
    productosMap: Map<String, Producto> = emptyMap()
): Metricas {
    val total = redondear(ventas.sumOf { it.total }, 2)
    val numVentas = ventas.size
    val ticket = if (numVentas > 0) redondear(total / numVentas, 2) else 0.0

    val costoTotal = redondear(ventas.flatMap { it.lineas }.sumOf { linea ->
        val precioCompraUnitario = if (linea.precioCompra > 0) {
            linea.precioCompra
        } else {
            productosMap[linea.productoId]?.precioCompra ?: 0.0
        }
        linea.cantidad * precioCompraUnitario
    }, 2)

    val gananciaNeta = redondear(total - costoTotal, 2)
    val margenGanancia = if (total > 0) redondear((gananciaNeta / total) * 100, 2) else 0.0

    // Ventas por día, rellenando con 0 los días sin ventas
    val claveDia = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val etiquetaDia = SimpleDateFormat("dd/MM", Locale.getDefault())
    val totalPorDia = ventas
        .groupBy { claveDia.format(it.fecha) }
        .mapValues { (_, lista) -> lista.sumOf { it.total } }

    val cal = Calendar.getInstance().apply { time = desde }
    val porDia = (0 until dias).map {
        val dia = DiaVenta(etiquetaDia.format(cal.time), totalPorDia[claveDia.format(cal.time)] ?: 0.0)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        dia
    }

    // Top productos por ingresos
    val top = ventas.flatMap { it.lineas }
        .groupBy { it.productoId }
        .map { (_, lineas) ->
            ProductoVendido(
                nombre = lineas.first().nombre,
                unidad = lineas.first().unidad,
                cantidad = redondear(lineas.sumOf { it.cantidad }, 3),
                ingresos = redondear(lineas.sumOf { it.subtotal }, 2)
            )
        }
        .sortedByDescending { it.ingresos }
        .take(5)

    return Metricas(total, gananciaNeta, margenGanancia, numVentas, ticket, porDia, top)
}