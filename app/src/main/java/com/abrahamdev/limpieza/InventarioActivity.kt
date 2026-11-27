package com.abrahamdev.limpieza

import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import com.abrahamdev.limpieza.utilidades.DialogoOperacion
import android.widget.CheckBox
import android.widget.EditText
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.LinearLayoutManager
import com.abrahamdev.limpieza.adapters.InventarioAdapter
import com.abrahamdev.limpieza.databinding.ActivityInventarioBinding
import com.abrahamdev.limpieza.modelos.Producto
import com.abrahamdev.limpieza.servicios.AuthService
import com.abrahamdev.limpieza.servicios.ProductoService
import com.abrahamdev.limpieza.utilidades.parseDecimal
import com.abrahamdev.limpieza.utilidades.redondear
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.firestore.ListenerRegistration

class InventarioActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInventarioBinding
    private val adapter = InventarioAdapter { producto -> mostrarOpciones(producto) }
    private val productoService = ProductoService()
    private val authServicio = AuthService()

    private var listaCompleta: List<Producto> = emptyList()
    private var textoBusqueda: String = ""
    private var listener: ListenerRegistration? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInventarioBinding.inflate(layoutInflater)
        setContentView(binding.root)

        configurarUI()
    }

    override fun onStart() {
        super.onStart()
        authServicio.asegurarSesion(
            alListo = { iniciarListener() },
            alError = { Toast.makeText(this, "No se pudo iniciar sesión: ${it.message}", Toast.LENGTH_LONG).show() }
        )
    }

    override fun onStop() {
        super.onStop()
        listener?.remove()
    }

    // ==========================================================
    // CONFIGURACIÓN INICIAL Y LISTENERS
    // ==========================================================

    private fun configurarUI() {
        binding.recyclerInventario.layoutManager = LinearLayoutManager(this)
        binding.recyclerInventario.adapter = adapter

        binding.fabAgregarProducto.setOnClickListener {
            mostrarDialogoProducto()
        }

        binding.edtBuscarInventario.doOnTextChanged { texto, _, _, _ ->
            textoBusqueda = texto?.toString().orEmpty()
            aplicarFiltro()
        }
    }

    private fun iniciarListener() {
        if (isFinishing || isDestroyed) return

        listener?.remove()
        listener = productoService.escucharProductos(
            alCambiar = {
                listaCompleta = it
                aplicarFiltro()
            },
            alError = { Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_LONG).show() }
        )
    }

    private fun aplicarFiltro() {
        val filtro = textoBusqueda.trim()
        val resultado = listaCompleta
            .filter { it.activo } // Si filtras productos activos
            .filter { filtro.isEmpty() || it.nombre.contains(filtro, ignoreCase = true) }
            .sortedWith(
                compareBy<Producto> { redondear(it.existencia, 3) <= 0.0 } // false (con stock) van primero, true (sin stock) al final
                    .thenBy { it.nombre }                     // orden alfabético secundario
            )

        adapter.submitList(resultado)
        binding.txtSinResultados.visibility = if (resultado.isEmpty()) View.VISIBLE else View.GONE
    }

    // ==========================================================
    // GESTIÓN DE DIÁLOGOS (CREAR / EDITAR)
    // ==========================================================

    private fun mostrarDialogoProducto(producto: Producto? = null) {
        val vista = layoutInflater.inflate(R.layout.dialogo_agregarproducto, null)
        val chkFraccionable = vista.findViewById<CheckBox>(R.id.chkFraccionable)
        val edtNombre = vista.findViewById<EditText>(R.id.edtNombre)
        val edtPrecio = vista.findViewById<EditText>(R.id.edtPrecio)
        val edtPrecioCompra = vista.findViewById<EditText>(R.id.edtPrecioCompra)
        val edtExistencia = vista.findViewById<EditText>(R.id.edtExistencia)
        val spnUnidad = vista.findViewById<Spinner>(R.id.spnUnidad)

        val opcionesUnidad = resources.getStringArray(R.array.opciones_unidad)
        val adapterUnidad = ArrayAdapter(this, android.R.layout.simple_spinner_item, opcionesUnidad)
        adapterUnidad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spnUnidad.adapter = adapterUnidad

        spnUnidad.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (producto == null) {
                    val seleccion = parent?.getItemAtPosition(position).toString()
                    chkFraccionable.isChecked = seleccion.equals("Litro", ignoreCase = true)
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        producto?.let {
            edtNombre.setText(it.nombre)
            edtPrecio.setText(it.precio.toString())
            edtPrecioCompra.setText(it.precioCompra.toString())
            edtExistencia.setText(it.existencia.toString())
            val index = opcionesUnidad.indexOfFirst { opt -> opt.equals(it.unidad, ignoreCase = true) }
            if (index >= 0) spnUnidad.setSelection(index)
            chkFraccionable.isChecked = it.fraccionable
        }

        val builder = AlertDialog.Builder(this)
            .setTitle(if (producto == null) "Nuevo producto" else "Editar producto")
            .setView(vista)
            .setPositiveButton("Guardar") { _, _ ->
                guardarProducto(
                    producto,
                    edtNombre.text.toString().trim(),
                    edtPrecio.text.toString(),
                    edtPrecioCompra.text.toString(),
                    edtExistencia.text.toString(),
                    spnUnidad.selectedItem?.toString() ?: "Litro",
                    chkFraccionable.isChecked
                )
            }
            .setNegativeButton("Cancelar", null)

        if (producto != null) {
            builder.setNeutralButton("Eliminar") { _, _ -> confirmarEliminar(producto) }
        }
        builder.show()
    }

    private fun guardarProducto(
        existente: Producto?,
        nombre: String,
        precioTxt: String,
        precioCompraTxt: String,
        existenciaTxt: String,
        unidad: String,
        fraccionable: Boolean
    ) {
        val precio = precioTxt.parseDecimal()
        val precioCompra = precioCompraTxt.parseDecimal() ?: 0.0
        val existencia = existenciaTxt.parseDecimal()?.let { redondear(it, 3) }

        if (nombre.isEmpty() || precio == null || precio < 0 || precioCompra < 0 ||
            existencia == null || existencia < 0
        ) {
            Toast.makeText(this, "Revisa los datos ingresados", Toast.LENGTH_SHORT).show()
            return
        }
        if (!fraccionable && existencia % 1.0 != 0.0) {
            Toast.makeText(this, "Marca \"Se vende por fracciones\" para usar decimales", Toast.LENGTH_LONG).show()
            return
        }

        val alError: (Exception) -> Unit = {
            Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_LONG).show()
        }

        val dialogo = DialogoOperacion(
            activity = this,
            tituloProceso = "Guardando producto...",
            descripcionProceso = "Estamos guardando la información del producto.",
            tituloExito = "¡Producto guardado!",
            descripcionExito = "El producto se registró correctamente."
        )
        if (existente == null) {
            dialogo.mostrar()
            productoService.agregar(
                Producto(
                    nombre = nombre,
                    precio = precio,
                    precioCompra = precioCompra,
                    existencia = existencia,
                    unidad = unidad,
                    fraccionable = fraccionable
                ),
                alCompletar = {
                    dialogo.mostrarExito()
                },
                alError = {
                    dialogo.cerrar()
                    alError(it)
                }
            )
        } else {
            productoService.actualizar(
                existente.copy(
                    nombre = nombre, precio = precio, precioCompra = precioCompra, existencia = existencia,
                    unidad = unidad, fraccionable = fraccionable
                ),
                alCompletar = { Toast.makeText(this, "Producto actualizado", Toast.LENGTH_SHORT).show() },
                alError = alError
            )
        }
    }

    // ==========================================================
    // MENÚ DE OPCIONES Y ELIMINACIÓN
    // ==========================================================

    private fun mostrarOpciones(producto: Producto) {
        val opciones = arrayOf("Editar", "Eliminar")
        val adapterOpciones = object : ArrayAdapter<String>(
            this,
            android.R.layout.select_dialog_item,
            android.R.id.text1,
            opciones
        ) {
            override fun getView(position: Int, convertView: View?, parent: android.view.ViewGroup): View {
                val view = super.getView(position, convertView, parent)
                val textView = view.findViewById<TextView>(android.R.id.text1)

                when (position) {
                    0 -> textView.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_edit, 0, 0, 0)
                    1 -> textView.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_delete, 0, 0, 0)
                }

                textView.compoundDrawablePadding = 32
                textView.textSize = 16f
                return view
            }
        }

        MaterialAlertDialogBuilder(this)
            .setTitle(producto.nombre)
            .setAdapter(adapterOpciones) { _, which ->
                when (which) {
                    0 -> mostrarDialogoProducto(producto)
                    1 -> confirmarEliminar(producto)
                }
            }
            .show()
    }

    private fun confirmarEliminar(producto: Producto) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar producto")
            .setMessage("¿Eliminar \"${producto.nombre}\"? Esta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { _, _ ->
                productoService.eliminar(
                    producto.id,
                    alCompletar = { Toast.makeText(this, "Producto eliminado", Toast.LENGTH_SHORT).show() },
                    alError = { Toast.makeText(this, "Error: ${it.message}", Toast.LENGTH_LONG).show() }
                )
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

}