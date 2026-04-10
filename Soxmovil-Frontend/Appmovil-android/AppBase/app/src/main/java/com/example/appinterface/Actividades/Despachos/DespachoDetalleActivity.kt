package com.example.appinterface.Actividades.Despachos

import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Api.Despachos.ApiDespachos
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Despachos.Despachos
import com.example.appinterface.R
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class DespachoDetalleActivity : AppCompatActivity() {

    private val api: ApiDespachos = RetrofitInstance.apiDespachos
    private var despacho: Despachos? = null
    private var modo: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_despachos_detalle)

        val etIdDespacho    : TextView    = findViewById(R.id.etIdDespacho)
        val etVehiculos     : EditText    = findViewById(R.id.etVehiculos)
        val etUsuariosH     : EditText    = findViewById(R.id.etUsuariosH)
        val etTipopagoH     : EditText    = findViewById(R.id.etTipopagoH)
        val etFechaH        : EditText    = findViewById(R.id.etFechaH)
        val etNegociacion   : EditText    = findViewById(R.id.etNegociacion)
        val etAnticipo      : EditText    = findViewById(R.id.etAnticipo)
        val etSaldo         : EditText    = findViewById(R.id.etSaldo)
        val etObservacionesH: EditText    = findViewById(R.id.etObservacionesH)
        val btnGuardar      : LinearLayout = findViewById(R.id.btnGuardar)
        val btnCancelar     : LinearLayout = findViewById(R.id.btnCancelar)

        despacho = intent.getSerializableExtra("despacho") as? Despachos
        modo     = intent.getStringExtra("modo")

        despacho?.let {
            etIdDespacho.text = it.id?.toString() ?: "—"
            etVehiculos.setText(it.vehiculos_id.toString())
            etUsuariosH.setText(it.usuarios_id.toString())
            etTipopagoH.setText(it.tipo_pago_id.toString())
            etFechaH.setText(it.fecha_despacho)
            etNegociacion.setText(it.negociacion.toString())
            etAnticipo.setText(it.anticipo.toString())
            etSaldo.setText(it.saldo.toString())
            etObservacionesH.setText(it.observaciones_mer ?: "")
        }

        if (modo == "CONSULTA") {
            listOf(etVehiculos, etUsuariosH, etTipopagoH,
                etFechaH, etNegociacion, etAnticipo, etSaldo, etObservacionesH
            ).forEach { it.isEnabled = false }
            btnGuardar.isEnabled = false
            btnGuardar.alpha     = 0.4f
        }

        btnGuardar.setOnClickListener {
            val despachoEditado = Despachos(
                id               = despacho?.id ?: 0,
                vehiculos_id     = etVehiculos.text.toString().toIntOrNull() ?: 0,
                usuarios_id      = etUsuariosH.text.toString().toIntOrNull() ?: 0,
                tipo_pago_id     = etTipopagoH.text.toString().toIntOrNull() ?: 1,
                fecha_despacho   = etFechaH.text.toString(),
                negociacion      = etNegociacion.text.toString().toDoubleOrNull() ?: 0.0,
                anticipo         = etAnticipo.text.toString().toDoubleOrNull() ?: 0.0,
                saldo            = etSaldo.text.toString().toDoubleOrNull() ?: 0.0,
                observaciones_mer = etObservacionesH.text.toString()
            )

            Log.d("DespachoDetalle", "Actualizando ID=${despachoEditado.id}")

            despachoEditado.id?.let { id ->
                api.updateDespacho(id, despachoEditado)
                    .enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                Toast.makeText(this@DespachoDetalleActivity,
                                    "Despacho actualizado", Toast.LENGTH_SHORT).show()
                                finish()
                            } else {
                                Toast.makeText(this@DespachoDetalleActivity,
                                    "Error ${response.code()}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Toast.makeText(this@DespachoDetalleActivity,
                                "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
            }
        }

        btnCancelar.setOnClickListener { finish() }
    }
}