package com.abrahamdev.limpieza.modelos

import com.abrahamdev.limpieza.utilidades.redondear

data class ItemCarrito(
    val producto: Producto,
    val cantidad: Double
) {
    val subtotal: Double get() = redondear(producto.precio * cantidad, 2)
}