package com.example.appinterface.Actividades.Devoluciones

import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Api.Devoluciones.ApiDevoluciones
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Devoluciones.Devoluciones
import com.example.appinterface.R
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DevolucionDetalleActivity : AppCompatActivity() {

    private val api: ApiDevoluciones = RetrofitInstance.apiDevoluciones
    private var devolucion: Devoluciones? = null
    private var modo: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_devoluciones_detalle)

        val etIdDevolucion  : TextView    = findViewById(R.id.etIdDevolucion)
        val etMercanciaD    : EditText    = findViewById(R.id.etMercanciaD)
        val etDespachosD    : EditText    = findViewById(R.id.etDespachosD)
        val etUsuariosD     : EditText    = findViewById(R.id.etUsuariosD)
        val etFechaD        : EditText    = findViewById(R.id.etFechaD)
        val etMotivo        : EditText    = findViewById(R.id.etMotivo)
        val etEstadoD       : EditText    = findViewById(R.id.etEstadoD)
        val etObservacionesD: EditText    = findViewById(R.id.etObservacionesD)
        val btnGuardar      : LinearLayout = findViewById(R.id.btnGuardar)
        val btnCancelar     : LinearLayout = findViewById(R.id.btnCancelar)

        devolucion = intent.getSerializableExtra("devolucion") as? Devoluciones
        modo       = intent.getStringExtra("modo")

        devolucion?.let {
            etIdDevolucion.text = it.id?.toString() ?: "—"
            etMercanciaD.setText(it.numero_remesa)
            etDespachosD.setText(it.despachos_id.toString())
            etUsuariosD.setText(it.usuarios_id.toString())
            etFechaD.setText(it.fecha_devolucion)
            etMotivo.setText(it.motivo_devolucion)
            etEstadoD.setText(it.estado_devolucion)
            etObservacionesD.setText(it.observaciones ?: "")
        }

        if (modo == "CONSULTA") {
            listOf(etMercanciaD, etDespachosD, etUsuariosD, etFechaD,
                etMotivo, etEstadoD, etObservacionesD
            ).forEach { it.isEnabled = false }
            btnGuardar.isEnabled = false
            btnGuardar.alpha     = 0.4f
        }

        btnGuardar.setOnClickListener {
            val devolucionEditada = Devoluciones(
                id                = devolucion?.id ?: 0,
                numero_remesa   = etMercanciaD.text.toString(),
                despachos_id      = etDespachosD.text.toString().toIntOrNull() ?: 0,
                usuarios_id       = etUsuariosD.text.toString().toIntOrNull() ?: 0,
                fecha_devolucion  = etFechaD.text.toString(),
                motivo_devolucion = etMotivo.text.toString(),
                estado_devolucion = etEstadoD.text.toString(),
                observaciones     = etObservacionesD.text.toString()
            )

            Log.d("DevolucionDetalle", "Actualizando ID=${devolucionEditada.id}")

            devolucionEditada.id?.let { id ->
                api.updateDevolucion(id, devolucionEditada)
                    .enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                Toast.makeText(this@DevolucionDetalleActivity,
                                    "Devolución actualizada", Toast.LENGTH_SHORT).show()
                                finish()
                            } else {
                                Toast.makeText(this@DevolucionDetalleActivity,
                                    "Error ${response.code()}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Toast.makeText(this@DevolucionDetalleActivity,
                                "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
            }
        }

        btnCancelar.setOnClickListener { finish() }
    }
}

