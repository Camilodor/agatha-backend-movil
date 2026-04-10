package com.example.appinterface.Actividades.Dashboard

import android.content.Intent
import android.os.Bundle
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Actividades.Despachos.DespachosActivity
import com.example.appinterface.Actividades.Devoluciones.DevolucionesActivity
import com.example.appinterface.Actividades.Entregas.EntregasActivity
import com.example.appinterface.Actividades.Login.LoginActivity
import com.example.appinterface.Actividades.Mercancias.MercanciasActivity
import com.example.appinterface.Actividades.Proveedores.ProveedoresActivity
import com.example.appinterface.Actividades.Seguimientos.SeguimientosActivity
import com.example.appinterface.Actividades.TipoPago.TipoPagoActivity
import com.example.appinterface.Actividades.Usuarios.UsuariosActivity
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.R
import com.example.appinterface.Utils.SessionManager
import com.google.android.material.card.MaterialCardView

class DashboardAdminActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_dashboard_admin)

        val session = SessionManager(this)

        RetrofitInstance.token = session.getToken() ?: ""

        findViewById<TextView>(R.id.tvNombre).text = session.getNombres() ?: "Administrador"
        findViewById<TextView>(R.id.tvRol).text    = session.getRol()    ?: "Administrador"

        // Navegación a módulos
        findViewById<MaterialCardView>(R.id.cardUsuarios).setOnClickListener {
            startActivity(Intent(this, UsuariosActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardProveedores).setOnClickListener {
            startActivity(Intent(this, ProveedoresActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardMercancias).setOnClickListener {
            startActivity(Intent(this, MercanciasActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardDespachos).setOnClickListener {
            startActivity(Intent(this, DespachosActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardEntregas).setOnClickListener {
            startActivity(Intent(this, EntregasActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardDevoluciones).setOnClickListener {
            startActivity(Intent(this, DevolucionesActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardSeguimientos).setOnClickListener {
            startActivity(Intent(this, SeguimientosActivity::class.java))
        }
        findViewById<MaterialCardView>(R.id.cardTipoPago).setOnClickListener {
            startActivity(Intent(this, TipoPagoActivity::class.java))
        }

        findViewById<MaterialCardView>(R.id.cardCerrarSesion).setOnClickListener {
            session.cerrarSesion()
            val intent = Intent(this, LoginActivity::class.java)
            intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            startActivity(intent)
        }
    }
}