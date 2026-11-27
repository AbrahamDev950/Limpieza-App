package com.abrahamdev.limpieza

import android.content.Intent
import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import android.widget.Toast
import androidx.cardview.widget.CardView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)

        val botonNuevaVenta = findViewById<CardView>(R.id.cardNuevaVenta)
        val botonInventario = findViewById<CardView>(R.id.cardInventario)
        val botonCorte = findViewById<CardView>(R.id.cardCorte)

        botonNuevaVenta.setOnClickListener { view ->
            view.animateClick {
                val intent = Intent(this, VentaActivity::class.java)
                startActivity(intent)
            }
        }

        botonInventario.setOnClickListener {
            view ->
            view.animateClick {
                val intent = Intent(this, InventarioActivity::class.java)
                startActivity(intent)
            }
        }

        botonCorte.setOnClickListener { view ->
            view.animateClick {
                val intent = Intent(this, MetricasActivity::class.java)
                startActivity(intent)
            }
        }
    }
}