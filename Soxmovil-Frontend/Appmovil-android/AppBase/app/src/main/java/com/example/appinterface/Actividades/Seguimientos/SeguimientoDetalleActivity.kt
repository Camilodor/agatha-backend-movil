package com.example.appinterface.Actividades.Seguimientos

import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Api.Seguimientos.ApiSeguimientos
import com.example.appinterface.Modelos.Seguimientos.Seguimientos
import com.example.appinterface.R

class SeguimientoDetalleActivity : AppCompatActivity() {

    private val api: ApiSeguimientos = RetrofitInstance.apiSeguimientos
    private var seguimiento: Seguimientos? = null
    private var modo: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_seguimientos_detalle)

        val etIdSeguimientos : TextView    = findViewById(R.id.etIdSeguimientos)
        val etMercanciasS    : EditText    = findViewById(R.id.etMercanciasS)
        val etEstadoS        : EditText    = findViewById(R.id.etEstadoS)
        val etObservacionesS : EditText    = findViewById(R.id.etObservacionesS)
        val btnCancelar      : LinearLayout = findViewById(R.id.btnCancelar)

        seguimiento = intent.getSerializableExtra("seguimiento") as? Seguimientos
        modo        = intent.getStringExtra("modo")

        seguimiento?.let {
            etIdSeguimientos.text = it.id?.toString() ?: "—"
            etMercanciasS.setText(it.mercancias_id.toString())
            etEstadoS.setText(it.estado)
            etObservacionesS.setText(it.observaciones ?: "")
        }

        etMercanciasS.isEnabled    = false
        etEstadoS.isEnabled        = false
        etObservacionesS.isEnabled = false

        btnCancelar.setOnClickListener {
            Log.d("SeguimientoDetalle", "Cerrar")
            finish()
        }
    }
}