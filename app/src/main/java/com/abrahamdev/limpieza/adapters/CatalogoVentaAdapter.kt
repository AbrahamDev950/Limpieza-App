package com.abrahamdev.limpieza.adapters

import android.util.Log
import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.abrahamdev.limpieza.animateClick
import com.abrahamdev.limpieza.databinding.ItemProductoVentaBinding
import com.abrahamdev.limpieza.modelos.Producto
import com.abrahamdev.limpieza.utilidades.formatoCantidad
import com.abrahamdev.limpieza.utilidades.redondear

class CatalogoVentaAdapter(
    private val alTocar: (Producto) -> Unit
) : ListAdapter<Producto, CatalogoVentaAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemProductoVentaBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(producto: Producto, alTocar: (Producto) -> Unit) {
            val sinStock = redondear(producto.existencia, 3) <= 0.0

            // 1. Apariencia visual rápida (opacidad + color de fondo grisáceo)
            val colorFondo = if (sinStock) android.graphics.Color.parseColor("#ECEFF1") else android.graphics.Color.WHITE
            binding.root.setCardBackgroundColor(colorFondo)
            binding.root.alpha = if (sinStock) 0.6f else 1.0f

            // 2. Textos
            binding.txtVentaNombre.text = producto.nombre
            binding.txtVentaPrecio.text = "$%.2f".format(producto.precio)

            binding.txtVentaExistencia.text = if (sinStock) {
                "AGOTADO"
            } else {
                "Disponible: ${producto.existencia.formatoCantidad()} ${producto.unidad}"
            }

            // 3. Control de clics según el stock
            if (sinStock) {
                binding.root.setOnClickListener(null)
                binding.root.isClickable = false
                binding.root.isFocusable = false
            } else {
                binding.root.isClickable = true
                binding.root.isFocusable = true
                binding.root.setOnClickListener { view ->
                    view.animateClick { alTocar(producto) }
                }
            }
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemProductoVentaBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), alTocar)


    }

    companion object DiffCallback : DiffUtil.ItemCallback<Producto>() {
        override fun areItemsTheSame(a: Producto, b: Producto) = a.id == b.id
        override fun areContentsTheSame(a: Producto, b: Producto) = a == b
    }
}