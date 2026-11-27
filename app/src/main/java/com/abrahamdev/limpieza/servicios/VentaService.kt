package com.abrahamdev.limpieza.servicios

import com.abrahamdev.limpieza.modelos.ItemCarrito
import com.abrahamdev.limpieza.utilidades.redondear
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException

class VentaService {

    private val db = FirebaseFirestore.getInstance()

    fun registrarVenta(
        items: List<ItemCarrito>,
        total: Double,
        alCompletar: () -> Unit,
        alError: (Exception) -> Unit
    ) {
        val ventaRef = db.collection("venta").document()

        db.runTransaction { tx ->
            val lecturas = items.map { item ->
                item to tx.get(db.collection("producto").document(item.producto.id))
            }

            lecturas.forEach { (item, snap) ->
                val existencia = snap.getDouble("Existencia") ?: 0.0
                if (!snap.exists() || existencia + 0.0001 < item.cantidad) {
                    throw FirebaseFirestoreException(
                        "Existencia insuficiente de ${item.producto.nombre}",
                        FirebaseFirestoreException.Code.ABORTED
                    )
                }
            }

            lecturas.forEach { (item, snap) ->
                val existencia = snap.getDouble("Existencia") ?: 0.0
                tx.update(snap.reference, "Existencia", redondear(existencia - item.cantidad, 3))
            }

            val detalle = items.map {
                mapOf(
                    "productoId" to it.producto.id,
                    "nombre" to it.producto.nombre,
                    "unidad" to it.producto.unidad,
                    "precio" to it.producto.precio,
                    "precioCompra" to it.producto.precioCompra,
                    "cantidad" to it.cantidad,
                    "subtotal" to it.subtotal
                )
            }
            tx.set(
                ventaRef,
                mapOf(
                    "fecha" to FieldValue.serverTimestamp(),
                    "total" to total,
                    "lineas" to items.size,
                    "detalle" to detalle
                )
            )
            null
        }
            .addOnSuccessListener { alCompletar() }
            .addOnFailureListener { alError(it) }
    }
}