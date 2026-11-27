package com.abrahamdev.limpieza.adapters

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.abrahamdev.limpieza.databinding.ItemCarritoBinding
import com.abrahamdev.limpieza.modelos.ItemCarrito
import com.abrahamdev.limpieza.utilidades.formatoCantidad

class CarritoAdapter(
    private val alSumar: (ItemCarrito) -> Unit,
    private val alRestar: (ItemCarrito) -> Unit,
    private val alEditar: (ItemCarrito) -> Unit
) : ListAdapter<ItemCarrito, CarritoAdapter.ViewHolder>(DiffCallback) {

    class ViewHolder(private val binding: ItemCarritoBinding) :
        RecyclerView.ViewHolder(binding.root) {

        fun bind(
            item: ItemCarrito,
            alSumar: (ItemCarrito) -> Unit,
            alRestar: (ItemCarrito) -> Unit,
            alEditar: (ItemCarrito) -> Unit
        ) {
            binding.txtCarritoNombre.text = item.producto.nombre
            binding.txtCarritoSubtotal.text =
                "${item.cantidad.formatoCantidad()} ${item.producto.unidad} x $%.2f = $%.2f"
                    .format(item.producto.precio, item.subtotal)
            binding.txtCantidad.text = item.cantidad.formatoCantidad()
            binding.btnSumar.setOnClickListener { alSumar(item) }
            binding.btnRestar.setOnClickListener { alRestar(item) }
            binding.txtCantidad.setOnClickListener { alEditar(item) }
        }
    }


    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = ViewHolder(
        ItemCarritoBinding.inflate(LayoutInflater.from(parent.context), parent, false)
    )

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(getItem(position), alSumar, alRestar, alEditar)
    }

    companion object DiffCallback : DiffUtil.ItemCallback<ItemCarrito>() {
        override fun areItemsTheSame(a: ItemCarrito, b: ItemCarrito) =
            a.producto.id == b.producto.id
        override fun areContentsTheSame(a: ItemCarrito, b: ItemCarrito) = a == b
    }
}