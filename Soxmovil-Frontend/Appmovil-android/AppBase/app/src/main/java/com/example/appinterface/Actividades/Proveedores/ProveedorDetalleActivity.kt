package com.example.appinterface.Actividades.Proveedores

import android.os.Bundle
import android.util.Log
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.example.appinterface.Api.Proveedores.ApiProveedores
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Proveedores.Proveedores
import com.example.appinterface.R
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response

class ProveedorDetalleActivity : AppCompatActivity() {

    private val api: ApiProveedores = RetrofitInstance.apiProveedores
    private var proveedor: Proveedores? = null
    private var modo: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proveedores_detalle)

        val etIdProveedor : TextView    = findViewById(R.id.etIdProveedor)
        val etUsuariosP   : EditText    = findViewById(R.id.etUsuariosP)
        val etNombres     : EditText    = findViewById(R.id.etNombres)
        val etDescripcionP: EditText    = findViewById(R.id.etDescripcionP)
        val btnGuardar    : LinearLayout = findViewById(R.id.btnGuardar)
        val btnCancelar   : LinearLayout = findViewById(R.id.btnCancelar)

        proveedor = intent.getSerializableExtra("proveedor") as? Proveedores
        modo      = intent.getStringExtra("modo")

        proveedor?.let {
            etIdProveedor.text = it.id?.toString() ?: "—"
            etUsuariosP.setText(it.usuarios_id.toString())
            etNombres.setText(it.nombre)
            etDescripcionP.setText(it.descripcion)
        }

        if (modo == "CONSULTA") {
            etUsuariosP.isEnabled    = false
            etNombres.isEnabled      = false
            etDescripcionP.isEnabled = false
            btnGuardar.isEnabled     = false
            btnGuardar.alpha         = 0.4f
        }

        btnGuardar.setOnClickListener {
            val proveedorEditado = Proveedores(
                id          = proveedor?.id ?: 0,
                usuarios_id = etUsuariosP.text.toString().toIntOrNull() ?: 0,
                nombre      = etNombres.text.toString(),
                descripcion = etDescripcionP.text.toString()
            )

            Log.d("ProveedorDetalle", "Actualizando proveedor ID=${proveedorEditado.id}")

            proveedorEditado.id?.let { id ->
                api.updateProveedor(id, proveedorEditado)
                    .enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                Toast.makeText(this@ProveedorDetalleActivity,
                                    "Proveedor actualizado", Toast.LENGTH_SHORT).show()
                                finish()
                            } else {
                                Toast.makeText(this@ProveedorDetalleActivity,
                                    "Error ${response.code()}", Toast.LENGTH_SHORT).show()
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Toast.makeText(this@ProveedorDetalleActivity,
                                "Error: ${t.message}", Toast.LENGTH_SHORT).show()
                        }
                    })
            }
        }

        btnCancelar.setOnClickListener { finish() }
    }
}