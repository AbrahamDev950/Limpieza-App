package com.abrahamdev.limpieza.servicios

import com.abrahamdev.limpieza.modelos.Producto
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ProductoService {

    private val coleccion = FirebaseFirestore.getInstance().collection("producto")

    fun agregar(
        producto: Producto,
        alCompletar: () -> Unit,
        alError: (Exception) -> Unit
    ) {
        coleccion.add(producto)
            .addOnSuccessListener { alCompletar() }
            .addOnFailureListener { alError(it) }
    }

    fun actualizar(
        producto: Producto,
        alCompletar: () -> Unit,
        alError: (Exception) -> Unit
    ){
        val datos = mapOf(
            "Nombre" to producto.nombre,
            "Precio" to producto.precio,
            "PrecioCompra" to producto.precioCompra,
            "Existencia" to producto.existencia,
            "Unidad" to producto.unidad,
            "Activo" to producto.activo,
            "Fraccionable" to producto.fraccionable
        )
        coleccion.document(producto.id).update(datos)
            .addOnSuccessListener { alCompletar() }
            .addOnFailureListener { alError(it) }
    }

    fun eliminar(
        id: String,
        alCompletar: () -> Unit,
        alError: (Exception) -> Unit
    ) {
        coleccion.document(id).delete()
            .addOnSuccessListener { alCompletar() }
            .addOnFailureListener { alError(it) }
    }
    fun escucharProductos(
        alCambiar: (List<Producto>) -> Unit,
        alError: (Exception) -> Unit
    ): ListenerRegistration {
        return coleccion.addSnapshotListener { snapshot, error ->
            if (error != null) {
                alError(error)
                return@addSnapshotListener
            }
            val lista = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(Producto::class.java)?.also { it.id = doc.id }
            } ?: emptyList()
            alCambiar(lista)
        }
    }

    fun obtenerProductos(
        alCompletar: (List<Producto>) -> Unit,
        alError: (Exception) -> Unit
    ) {
        coleccion.get()
            .addOnSuccessListener { snapshot ->
                alCompletar(
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(Producto::class.java)?.also { it.id = doc.id }
                    }
                )
            }
            .addOnFailureListener { alError(it) }
    }
}