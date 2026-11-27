package com.abrahamdev.limpieza.adapters

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.abrahamdev.limpieza.animateClick
import com.abrahamdev.limpieza.databinding.ItemInventarioBinding
import com.abrahamdev.limpieza.modelos.Producto
import com.abrahamdev.limpieza.utilidades.formatoCantidad
import com.abrahamdev.limpieza.utilidades.redondear

class InventarioAdapter(
    private val alTocarProducto: (Producto) -> Unit = {},
    private val alTocarProductoLong: (Producto) -> Unit = {}
) : ListAdapter<Producto, InventarioAdapter.ProductoViewHolder>(DiffCallback) {

    class ProductoViewHolder(private val binding: ItemInventarioBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(
            producto: Producto,
            alTocarProducto: (Producto) -> Unit,
            alTocarProductoLong: (Producto) -> Unit
        ) {
            val sinStock = redondear(producto.existencia, 3) <= 0.0


// 1. Apariencia para los productos sin stock (usando únicamente color de fondo sólido)
            val colorFondo = if (sinStock) android.graphics.Color.parseColor("#ECEFF1") else android.graphics.Color.WHITE
            binding.root.setCardBackgroundColor(colorFondo)
            binding.root.alpha = 1.0f // Aseguramos opacidad normal
            // Textos de la vista
            binding.txtNombreInv.text = producto.nombre

            binding.txtPrecioInv.text = if (producto.precioCompra > 0)
                "Venta: $%.2f | Compra: $%.2f / %s".format(producto.precio, producto.precioCompra, producto.unidad)
            else
                "Precio: $%.2f / %s".format(producto.precio, producto.unidad)

            // 2. Mostrar texto claro si está agotado o su cantidad normal
            binding.txtStock.text = if (sinStock) {
                "Agotado"
            } else {
                "${producto.existencia.formatoCantidad()} ${producto.unidad}"
            }

            // 3. Mantenemos el clic activo para poder editar/reabastecer productos agotados
            binding.root.setOnClickListener { view ->
                view.animateClick {
                    alTocarProducto(producto)
                }
            }

            binding.root.setOnLongClickListener {
                alTocarProductoLong(producto)
                true
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProductoViewHolder {
        val binding = ItemInventarioBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ProductoViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ProductoViewHolder, position: Int) {
        holder.bind(getItem(position), alTocarProducto, alTocarProductoLong)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<Producto>() {
        override fun areItemsTheSame(a: Producto, b: Producto) = a.id == b.id
        override fun areContentsTheSame(a: Producto, b: Producto) = a == b
    }
}