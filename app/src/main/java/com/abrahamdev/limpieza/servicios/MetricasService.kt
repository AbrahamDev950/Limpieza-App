package com.abrahamdev.limpieza.servicios

import com.abrahamdev.limpieza.LineaVenta
import com.abrahamdev.limpieza.VentaResumen
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import java.util.Date

class MetricasService {

    private val db = FirebaseFirestore.getInstance()

    fun obtenerVentas(
        desde: Date,
        alCompletar: (List<VentaResumen>) -> Unit,
        alError: (Exception) -> Unit
    ) {
        db.collection("venta")
            .whereGreaterThanOrEqualTo("fecha", Timestamp(desde))
            .get()
            .addOnSuccessListener { snapshot ->
                val ventas = snapshot.documents.mapNotNull { doc ->
                    val fecha = doc.getTimestamp("fecha")?.toDate() ?: return@mapNotNull null
                    val lineas = (doc.get("detalle") as? List<*>)
                        .orEmpty()
                        .mapNotNull { it as? Map<*, *> }
                        .map { m ->
                            LineaVenta(
                                productoId = m["productoId"] as? String ?: "",
                                nombre = m["nombre"] as? String ?: "",
                                unidad = m["unidad"] as? String ?: "",
                                cantidad = (m["cantidad"] as? Number)?.toDouble() ?: 0.0,
                                precioCompra = (m["precioCompra"] as? Number)?.toDouble() ?: 0.0,
                                subtotal = (m["subtotal"] as? Number)?.toDouble() ?: 0.0
                            )
                        }
                    VentaResumen(fecha, doc.getDouble("total") ?: 0.0, lineas)
                }
                alCompletar(ventas)
            }
            .addOnFailureListener { alError(it) }
    }
}