package com.example.appinterface.Actividades.Entregas

import android.os.Bundle
import android.util.Log
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Api.Entregas.ApiEntregas
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.R
import com.example.appinterface.Modelos.Entregas.Entregas
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class EntregaDetalleActivity : AppCompatActivity() {

    private val api: ApiEntregas = RetrofitInstance.apiEntregas
    private var entrega: Entregas? = null
    private var modo: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entrega_detalle)

        val etIdEntrega     : TextView    = findViewById(R.id.etIdEntrega)
        val etMercanciaE    : EditText    = findViewById(R.id.etMercanciaE)
        val etDespachosE    : EditText    = findViewById(R.id.etDespachosE)
        val etUsuariosE     : EditText    = findViewById(R.id.etUsuariosE)
        val etNombres       : EditText    = findViewById(R.id.etNombres)
        val etCelularE      : EditText    = findViewById(R.id.etCelularE)
        val etFecha         : EditText    = findViewById(R.id.etFecha)
        val etEstado        : EditText    = findViewById(R.id.etEstado)
        val etObservaciones : EditText    = findViewById(R.id.etObservaciones)
        val btnGuardar      : LinearLayout = findViewById(R.id.btnGuardar)
        val btnCancelar     : LinearLayout = findViewById(R.id.btnCancelar)

        entrega = intent.getSerializableExtra("entrega") as? Entregas
        modo    = intent.getStringExtra("modo")

        entrega?.let {
            etIdEntrega.text = it.id.toString()
            etMercanciaE.setText(it.numero_remesa )
            etDespachosE.setText(it.despachos_id.toString())
            etUsuariosE.setText(it.usuarios_id.toString())
            etNombres.setText(it.nombre_recibe)
            etCelularE.setText(it.numero_celular_recibe)
            etFecha.setText(it.fecha_entrega)
            etEstado.setText(it.estado_entrega)
            etObservaciones.setText(it.observaciones)
        }

        if (modo == "CONSULTA") {
            etMercanciaE.isEnabled    = false
            etDespachosE.isEnabled    = false
            etUsuariosE.isEnabled     = false
            etNombres.isEnabled       = false
            etCelularE.isEnabled      = false
            etFecha.isEnabled         = false
            etEstado.isEnabled        = false
            etObservaciones.isEnabled = false
            btnGuardar.isEnabled      = false
            btnGuardar.alpha          = 0.4f
        }

        btnGuardar.setOnClickListener {
            val entregaEditada = Entregas(
                id                    = entrega?.id ?: 0,
                numero_remesa        = etMercanciaE.text.toString(),
                despachos_id          = etDespachosE.text.toString().toIntOrNull() ?: 0,
                usuarios_id           = etUsuariosE.text.toString().toIntOrNull() ?: 0,
                nombre_recibe         = etNombres.text.toString(),
                numero_celular_recibe = etCelularE.text.toString(),
                fecha_entrega         = etFecha.text.toString(),
                estado_entrega        = etEstado.text.toString(),
                observaciones         = etObservaciones.text.toString()
            )

            api.updateEntrega(entregaEditada.id, entregaEditada)
                .enqueue(object : Callback<ResponseBody> {
                    override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                        if (response.isSuccessful) {
                            Toast.makeText(this@EntregaDetalleActivity,
                                "Entrega actualizada", Toast.LENGTH_SHORT).show()
                            finish()
                        } else {
                            Toast.makeText(this@EntregaDetalleActivity,
                                "Error ${response.code()}", Toast.LENGTH_SHORT).show()
                        }
                    }
                    override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                        Toast.makeText(this@EntregaDetalleActivity,
                            "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                    }
                })
        }

        btnCancelar.setOnClickListener { finish() }
    }
}