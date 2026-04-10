package com.example.appinterface.Actividades.TipoPago

import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Api.TipoPago.ApiTipoPago
import com.example.appinterface.Modelos.TipoPago.TipoPago
import com.example.appinterface.R
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class TipoPagoDetalleActivity : AppCompatActivity() {

    private val api: ApiTipoPago = RetrofitInstance.apiTipoPago
    private var tipopago: TipoPago? = null
    private var modo: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tipospago_detalle)

        val etIdTipoPago : TextView     = findViewById(R.id.etIdTIpoPago)
        val etNombresP   : EditText     = findViewById(R.id.etNombresP)
        val btnGuardar   : LinearLayout = findViewById(R.id.btnGuardar)
        val btnCancelar  : LinearLayout = findViewById(R.id.btnCancelar)

        tipopago = intent.getSerializableExtra("tipopago") as? TipoPago
        modo     = intent.getStringExtra("modo")

        tipopago?.let {
            etIdTipoPago.text = it.id?.toString() ?: "—"
            etNombresP.setText(it.nombre)
        }


        if (modo == "CONSULTA") {
            etNombresP.isEnabled  = false
            btnGuardar.visibility = android.view.View.GONE
        }

        btnGuardar.setOnClickListener {
            val tipopagoEditado = TipoPago(
                id     = tipopago?.id ?: 0,
                nombre = etNombresP.text.toString().trim()
            )

            Log.d("TipoPagoDetalle", "Actualizando tipo de pago ID=${tipopagoEditado.id}")

            tipopagoEditado.id?.let { id ->
                api.updateTipopago(id, tipopagoEditado)
                    .enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                Log.d("TipoPagoDetalle", "Actualizado correctamente")
                                Toast.makeText(
                                    this@TipoPagoDetalleActivity,
                                    "Tipo de pago actualizado correctamente",
                                    Toast.LENGTH_SHORT
                                ).show()
                                setResult(RESULT_OK)
                                finish()
                            } else {
                                Log.e("TipoPagoDetalle", "Error al actualizar: ${response.code()}")
                                Toast.makeText(
                                    this@TipoPagoDetalleActivity,
                                    "Error al actualizar: ${response.code()}",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Log.e("TipoPagoDetalle", "Fallo red: ${t.message}")
                            Toast.makeText(
                                this@TipoPagoDetalleActivity,
                                "Error: ${t.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    })
            }
        }

        btnCancelar.setOnClickListener {
            Log.d("TipoPagoDetalle", "Cerrar")
            finish()
        }
    }
}