package com.abrahamdev.limpieza

import android.os.Bundle
import android.widget.Toast
import com.abrahamdev.limpieza.utilidades.DialogoOperacion
import android.content.Intent
import android.net.Uri
import java.net.URLEncoder
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.widget.doOnTextChanged
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.LinearLayoutManager
import com.abrahamdev.limpieza.adapters.CarritoAdapter
import com.abrahamdev.limpieza.adapters.CatalogoVentaAdapter
import com.abrahamdev.limpieza.databinding.ActivityVentaBinding
import com.abrahamdev.limpieza.databinding.DialogConfirmarVentaBinding
import com.abrahamdev.limpieza.modelos.ItemCarrito
import com.abrahamdev.limpieza.modelos.Producto
import com.abrahamdev.limpieza.servicios.AuthService
import com.abrahamdev.limpieza.servicios.ProductoService
import com.abrahamdev.limpieza.servicios.VentaService
import com.abrahamdev.limpieza.utilidades.redondear
import com.google.firebase.firestore.ListenerRegistration
import android.text.InputType
import android.widget.EditText
import android.widget.FrameLayout
import com.abrahamdev.limpieza.utilidades.formatoCantidad
import com.abrahamdev.limpieza.utilidades.parseDecimal

class VentaActivity : AppCompatActivity() {

    private lateinit var binding: ActivityVentaBinding

    private val authService = AuthService()
    private val productoService = ProductoService()
    private val ventaService = VentaService()

    private var listener: ListenerRegistration? = null
    private var catalogoCompleto: List<Producto> = emptyList()
    private var textoBusqueda = ""
    private val carrito = mutableListOf<ItemCarrito>()

    private val catalogoAdapter = CatalogoVentaAdapter { alTocarProducto(it) }
    private val carritoAdapter = CarritoAdapter(
        alSumar = { cambiarCantidad(it, +1) },
        alRestar = { cambiarCantidad(it, -1) },
        alEditar = { pedirCantidad(it.producto) }
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        binding = ActivityVentaBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }

        binding.recyclerCatalogoVenta.layoutManager = GridLayoutManager(this, 2)
        binding.recyclerCatalogoVenta.adapter = catalogoAdapter

        binding.recyclerCarrito.layoutManager = LinearLayoutManager(this)
        binding.recyclerCarrito.adapter = carritoAdapter

        binding.edtBuscarProducto.doOnTextChanged { texto, _, _, _ ->
            textoBusqueda = texto?.toString().orEmpty()
            aplicarFiltro()
        }

        binding.btnCobrar.setOnClickListener { solicitarTelefonoYEnviarWhatsApp()}
        actualizarCarrito()
    }

    override fun onStart() {
        super.onStart()
        authService.asegurarSesion(
            alListo = { iniciarListener() },
            alError = { mostrar("No se pudo iniciar sesión: ${it.message}") }
        )
    }

    override fun onStop() {
        super.onStop()
        listener?.remove()
    }


    private fun iniciarListener() {
        if (isFinishing || isDestroyed) return
        listener?.remove()
        listener = productoService.escucharProductos(
            alCambiar = {
                catalogoCompleto = it
                aplicarFiltro()
            },
            alError = { mostrar("Error: ${it.message}") }
        )
    }

    private fun aplicarFiltro() {
        val filtro = textoBusqueda.trim()
        val resultado = catalogoCompleto
            .filter { it.activo }
            .filter { filtro.isEmpty() || it.nombre.contains(filtro, ignoreCase = true) }
            .sortedWith(
                compareBy<Producto> { redondear(it.existencia, 3) <= 0.0 } // false (con stock) van primero, true (sin stock) van al final
                    .thenBy { it.nombre }                     // orden alfabético secundario
            )
        catalogoAdapter.submitList(resultado)
    }

    private fun alTocarProducto(producto: Producto) {
        if (producto.fraccionable) {
            pedirCantidad(producto)           // pregunta cuánto
        } else {
            val actual = carrito.firstOrNull { it.producto.id == producto.id }?.cantidad ?: 0.0
            establecerCantidad(producto, actual + 1.0)
        }
    }

    private fun cambiarCantidad(item: ItemCarrito, direccion: Int) {
        val paso = if (item.producto.fraccionable) 0.5 else 1.0
        establecerCantidad(item.producto, item.cantidad + direccion * paso)
    }

    // Único punto donde se modifica el carrito: valida y actualiza
    private fun establecerCantidad(productoOriginal: Producto, cantidad: Double) {
        // Usa los datos más recientes del catálogo (precio y existencia)
        val producto = catalogoCompleto.firstOrNull { it.id == productoOriginal.id } ?: productoOriginal
        val cantidadFinal = redondear(cantidad, 3)
        val indice = carrito.indexOfFirst { it.producto.id == producto.id }

        when {
            cantidadFinal <= 0.0 -> if (indice != -1) carrito.removeAt(indice)

            cantidadFinal > producto.existencia + 0.001 -> {
                mostrar("Solo hay ${producto.existencia.formatoCantidad()} ${producto.unidad} de ${producto.nombre}")
                return
            }

            !producto.fraccionable && cantidadFinal % 1.0 != 0.0 -> {
                mostrar("${producto.nombre} solo se vende por unidades completas")
                return
            }

            else -> {
                val item = ItemCarrito(producto, cantidadFinal)
                if (indice == -1) carrito.add(item) else carrito[indice] = item
            }
        }
        actualizarCarrito()
    }

    private fun pedirCantidad(producto: Producto) {
        if(producto.existencia <= 0) return

        val actual = carrito.firstOrNull { it.producto.id == producto.id }?.cantidad
        val edt = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = "Cantidad en ${producto.unidad} (ej. 0.7)"
            actual?.let { setText(it.formatoCantidad()) }
        }
        val margen = (24 * resources.displayMetrics.density).toInt()
        val contenedor = FrameLayout(this).apply {
            setPadding(margen, margen / 2, margen, 0)
            addView(edt)
        }

        AlertDialog.Builder(this)
            .setTitle(producto.nombre)
            .setMessage("Disponible: ${producto.existencia.formatoCantidad()} ${producto.unidad}")
            .setView(contenedor)
            .setPositiveButton("Aceptar") { _, _ ->
                val cantidad = edt.text.toString().parseDecimal()
                if (cantidad == null) mostrar("Cantidad inválida")
                else establecerCantidad(producto, cantidad)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun actualizarCarrito() {
        carritoAdapter.submitList(carrito.toList())
        binding.txtTotalVenta.text = "$%.2f".format(totalCarrito())
        binding.txtCarritoVacio.isVisible = carrito.isEmpty()
        binding.recyclerCarrito.isVisible = carrito.isNotEmpty()
        binding.btnCobrar.isEnabled = carrito.isNotEmpty()
    }

    private fun totalCarrito() = redondear(carrito.sumOf { it.subtotal }, 2)

    private fun confirmarCobro() {
        if (carrito.isEmpty()) return

        AlertDialog.Builder(this)
            .setTitle("Finalizar venta")
            .setMessage("${carrito.size} producto(s)\nTotal: $%.2f".format(totalCarrito()))
            .setPositiveButton("Cobrar") { _, _ -> registrarVenta() }
            .setNegativeButton("Cancelar", null)
            .show()
    }



    private fun mandarTicketPorWhatsapp(telefonoCliente: String, resumenVenta: String) {
        try {
            // Limpiamos el teléfono (asegúrate de incluir el código de país, por ejemplo "52" para México seguido de los 10 dígitos)
            val telefonoLimpio = telefonoCliente.replace(Regex("[^0-9]"), "")

            // Codificamos el mensaje para que admita saltos de línea y emojis correctamente
            val mensajeCodificado = URLEncoder.encode(resumenVenta, "UTF-8")

            // Creamos la URL universal de WhatsApp
            val url = "https://api.whatsapp.com/send?phone=$telefonoLimpio&text=$mensajeCodificado"

            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
            startActivity(intent)
        } catch (e: Exception) {
            mostrar("No se pudo abrir WhatsApp: ${e.message}")
        }
    }

    private fun construirMensajeTicket(): String {
        val sb = StringBuilder()

        // Encabezado del Negocio (puedes cambiar "EcoClean" por el nombre de tu cremería/negocio)
        sb.append("           *ECO CLEAN*          \n")
        sb.append("_Productos de Limpieza a Granel_\n")
        sb.append("----------------------------------\n")
        sb.append("         *TICKET DE VENTA*      \n")

        // Fecha y hora actual formateada
        val fechaHoraActual = java.text.SimpleDateFormat("dd/MM/yyyy HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
        sb.append(" Fecha: $fechaHoraActual\n")
        sb.append("----------------------------------\n")

        for (item in carrito) {
            val nombre = item.producto.nombre
            val cantidad = item.cantidad.formatoCantidad()
            val unidad = item.producto.unidad
            val precioUnitario = item.producto.precio
            val subtotal = item.subtotal

            sb.append("• *$nombre*\n")
            sb.append("  $cantidad $unidad x $${"%.2f".format(precioUnitario)} = *$${"%.2f".format(subtotal)}*\n")
        }

        sb.append("----------------------------------\n")
        sb.append("*TOTAL A PAGAR: $${"%.2f".format(totalCarrito())}*\n")
        sb.append("----------------------------------\n")
        sb.append("¡Gracias por su preferencia! ✨\n")
        sb.append("Guarde este mensaje como su comprobante.")

        return sb.toString()
    }


    private fun solicitarTelefonoYEnviarWhatsApp() {
        if (carrito.isEmpty()) return

        val dialogBinding = DialogConfirmarVentaBinding.inflate(layoutInflater)

        dialogBinding.txtCantidadProductosDialog.text = "${carrito.size} artículos"

        // Construir el desglose y asignarlo al TextView recién creado
        val sbDesglose = StringBuilder()
        for (item in carrito) {
            val nombre = item.producto.nombre
            val cantidad = item.cantidad.formatoCantidad()
            val unidad = item.producto.unidad
            val precioUnitario = item.producto.precio
            val subtotal = item.subtotal

            sbDesglose.append("• $nombre\n")
            sbDesglose.append("  $cantidad $unidad x $${"%.2f".format(precioUnitario)} = $${"%.2f".format(subtotal)}\n\n")
        }

        dialogBinding.txtDesgloseDialog.text = sbDesglose.toString().trimEnd()

        dialogBinding.txtTotalDialog.text = "$${"%.2f".format(totalCarrito())}"

        val dialog = AlertDialog.Builder(this)
            .setTitle("Finalizar venta")
            .setView(dialogBinding.root)
            .setPositiveButton("Confirmar y cobrar", null)
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.setOnShowListener {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener {
                val telefono = dialogBinding.edtTelefonoDialog
                    .text.toString().trim()
                    .replace(Regex("[^0-9]"), "")

                if (telefono.isNotEmpty()) {
                    if (telefono.length != 10 && telefono.length != 12) {
                        dialogBinding.tilTelefono.error = "Ingresa un número válido de 10 dígitos"
                        return@setOnClickListener
                    }

                    val telefonoFinal = if (telefono.length == 10) "52$telefono" else telefono
                    dialog.dismiss()
                    registrarVentaYEnviar(telefonoFinal, construirMensajeTicket())
                } else {
                    dialog.dismiss()
                    registrarVenta()
                }
            }
        }

        dialog.show()
    }


    private fun registrarVentaYEnviar(telefono: String, ticket: String) {
        binding.btnCobrar.isEnabled = false

        val dialogo = DialogoOperacion(
            activity = this,
            tituloProceso = "Registrando venta...",
            descripcionProceso = "Estamos guardando la información de tu venta.",
            tituloExito = "¡Venta completada!",
            descripcionExito = "La venta se registró correctamente."
        ).mostrar()

        ventaService.registrarVenta(
            items = carrito.toList(),
            total = totalCarrito(),
            alCompletar = {
                val mensajeTicket = ticket

                carrito.clear()
                actualizarCarrito()

                dialogo.mostrarExito {
                    mandarTicketPorWhatsapp(telefono, mensajeTicket)
                }
            },
            alError = {
                dialogo.cerrar()
                binding.btnCobrar.isEnabled = true

                Toast.makeText(
                    this,
                    "Error al registrar la venta: ${it.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }
    private fun registrarVenta() {
        binding.btnCobrar.isEnabled = false   // evita cobrar dos veces con doble toque
        val dialogo = DialogoOperacion(
            activity = this,
            tituloProceso = "Registrando venta...",
            descripcionProceso = "Estamos guardando la información de tu venta.",
            tituloExito = "¡Venta completada!",
            descripcionExito = "La venta se registró correctamente."
        ).mostrar()

        ventaService.registrarVenta(
            items = carrito.toList(),
            total = totalCarrito(),
            alCompletar = {
                carrito.clear()
                actualizarCarrito()
                dialogo.mostrarExito()
            },
            alError = {
                dialogo.cerrar()
                binding.btnCobrar.isEnabled = carrito.isNotEmpty()
                mostrar("No se pudo registrar: ${it.message}")
            }
        )
    }



    private fun mostrar(mensaje: String) =
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()
}