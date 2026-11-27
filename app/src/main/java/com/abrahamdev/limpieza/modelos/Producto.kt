package com.abrahamdev.limpieza.modelos

import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.PropertyName

data class Producto(
    @get:Exclude var id: String = "",
    @get:PropertyName("Nombre") @set:PropertyName("Nombre") var nombre: String = "",
    @get:PropertyName("Precio") @set:PropertyName("Precio") var precio: Double = 0.0,
    @get:PropertyName("PrecioCompra") @set:PropertyName("PrecioCompra") var precioCompra: Double = 0.0,
    @get:PropertyName("Existencia") @set:PropertyName("Existencia") var existencia: Double = 0.0,
    @get:PropertyName("Unidad") @set:PropertyName("Unidad") var unidad: String = "",
    @get:PropertyName("Activo") @set:PropertyName("Activo") var activo: Boolean = true,
    @get:PropertyName("Fraccionable") @set:PropertyName("Fraccionable") var fraccionable: Boolean = false
)