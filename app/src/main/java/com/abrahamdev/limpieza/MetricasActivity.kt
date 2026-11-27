package com.abrahamdev.limpieza

import android.os.Bundle
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import com.abrahamdev.limpieza.databinding.ActivityMetricasBinding
import com.abrahamdev.limpieza.databinding.ItemTopProductoBinding
import com.abrahamdev.limpieza.modelos.Producto
import com.abrahamdev.limpieza.servicios.AuthService
import com.abrahamdev.limpieza.servicios.MetricasService
import com.abrahamdev.limpieza.servicios.ProductoService
import com.abrahamdev.limpieza.utilidades.formatoCantidad
import com.abrahamdev.limpieza.utilidades.inicioDelDia
import com.abrahamdev.limpieza.utilidades.redondear
import kotlin.collections.filter

class MetricasActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMetricasBinding

    private val authService = AuthService()
    private val metricasService = MetricasService()
    private val productoService = ProductoService()

    private var dias = 1
    private var peticionActual = 0   // descarta respuestas viejas si cambias de periodo rápido

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
//        window.statusBarColor = ContextCompat.getColor(this, android.R.color.white)
//        WindowCompat.getInsetsController(window, window.decorView)?.isAppearanceLightStatusBars = true
//
//        // Forzar barra de navegación blanca con iconos oscuros
//        window.navigationBarColor = ContextCompat.getColor(this, android.R.color.white)
//        WindowCompat.getInsetsController(window, window.decorView)?.isAppearanceLightNavigationBars = true
        enableEdgeToEdge()
        binding = ActivityMetricasBinding.inflate(layoutInflater)
        setContentView(binding.root)
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(android.R.id.content)) { view, windowInsets ->
            val insets = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(insets.left, insets.top, insets.right, insets.bottom)
            windowInsets
        }

        binding.chipsPeriodo.setOnCheckedStateChangeListener { _, ids ->
            dias = when (ids.firstOrNull()) {
                R.id.chip7 -> 7
                R.id.chip30 -> 30
                else -> 1
            }
            cargar()
        }
    }

    override fun onStart() {
        super.onStart()
        authService.asegurarSesion(
            alListo = { cargar() },
            alError = { mostrar("No se pudo iniciar sesión: ${it.message}") }
        )
    }

    private fun cargar() {
        if (isFinishing || isDestroyed) return
        val peticion = ++peticionActual
        val desde = inicioDelDia(dias - 1)

        productoService.obtenerProductos(
            alCompletar = { productos ->
                if (peticion == peticionActual && !isDestroyed) {
                    mostrarInventario(productos)
                    val productosMap = productos.associateBy { it.id }
                    metricasService.obtenerVentas(
                        desde = desde,
                        alCompletar = { ventas ->
                            if (peticion == peticionActual && !isDestroyed) {
                                mostrarVentas(calcularMetricas(ventas, desde, dias, productosMap))
                            }
                        },
                        alError = { mostrar("Error al leer ventas: ${it.message}") }
                    )
                }
            },
            alError = { mostrar("Error al leer productos: ${it.message}") }
        )
    }

    private fun mostrarVentas(m: Metricas) {
        binding.txtMetTotal.text = "$%.2f".format(m.total)
        binding.txtMetGanancia.text = "$%.2f".format(m.gananciaNeta)
        binding.txtMetMargen.text = "%.1f%%".format(m.margenGanancia)
        binding.txtMetNumVentas.text = m.numVentas.toString()
        binding.txtMetTicket.text = "$%.2f".format(m.ticketPromedio)

        // Con "Hoy" solo hay una barra, no aporta
        binding.cardGrafica.isVisible = dias > 1
        binding.barrasVentas.setDatos(m.porDia)
        val mejorDia = m.porDia.maxByOrNull { it.total }
        binding.txtMetMaximo.text =
            if (mejorDia != null && mejorDia.total > 0) "Mejor día: ${mejorDia.etiqueta} ($%.2f)".format(mejorDia.total)
            else "Sin ventas en este periodo"

        binding.contenedorTop.removeAllViews()
        if (m.topProductos.isEmpty()) {
            binding.contenedorTop.addView(textoSimple("Sin ventas en este periodo", "#757575"))
            return
        }
        val maximo = m.topProductos.first().ingresos.takeIf { it > 0 } ?: 1.0
        m.topProductos.forEach { p ->
            val fila = ItemTopProductoBinding.inflate(layoutInflater, binding.contenedorTop, false)
            fila.txtTopNombre.text = p.nombre
            fila.txtTopIngresos.text = "$%.2f".format(p.ingresos)
            fila.txtTopCantidad.text = "${p.cantidad.formatoCantidad()} ${p.unidad} vendidos"
            fila.barraTop.progress = (p.ingresos / maximo * 100).toInt()
            binding.contenedorTop.addView(fila.root)
        }
    }

    private fun mostrarInventario(productos: List<Producto>) {
        val activos = productos.filter { it.activo }
        val valorVenta = redondear(activos.sumOf { it.precio * it.existencia }, 2)
        val valorCompra = redondear(activos.sumOf { it.precioCompra * it.existencia }, 2)
        binding.txtMetValorInventario.text = "Valor a venta: $%.2f | Costo: $%.2f".format(valorVenta, valorCompra)

        val bajos = activos
            .filter { it.existencia <= UMBRAL_STOCK_BAJO }
            // Primero mostrar por nombre y luego por existencia
            .sortedWith(compareBy<Producto> { it.nombre }.thenBy { it.existencia })


        binding.contenedorStockBajo.removeAllViews()
        if (bajos.isEmpty()) {
            binding.contenedorStockBajo.addView(textoSimple("Todo con existencia suficiente", "#757575"))
        } else {
            bajos.forEach {
                binding.contenedorStockBajo.addView(
                    textoSimple("${it.nombre}: ${it.existencia.formatoCantidad()} ${it.unidad}", "#212121")
                )
            }
        }
    }

    private fun textoSimple(texto: String, color: String) = TextView(this).apply {
        text = texto
        textSize = 14f
        setTextColor(android.graphics.Color.parseColor(color))
        setPadding(0, (6 * resources.displayMetrics.density).toInt(), 0, 0)
    }

    private fun mostrar(mensaje: String) =
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show()

    companion object {
        private const val UMBRAL_STOCK_BAJO = 5.0
    }
}