package com.example.appinterface.Actividades.Devoluciones

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.appinterface.Api.Devoluciones.ApiDevoluciones
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Devoluciones.Devoluciones
import com.example.appinterface.R
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

class DevolucionFormActivity : AppCompatActivity() {

    private val api: ApiDevoluciones = RetrofitInstance.apiDevoluciones
    private var devolucionExistente: Devoluciones? = null
    private var photoFile: File? = null

    private val REQUEST_CAMERA     = 1
    private val REQUEST_PERMISSION = 100

    private lateinit var etMercanciaD    : EditText
    private lateinit var etDespachosD    : EditText
    private lateinit var etUsuariosD     : EditText
    private lateinit var etFechaD        : EditText
    private lateinit var etMotivo        : EditText
    private lateinit var etEstadoD       : EditText
    private lateinit var etObservacionesD: EditText
    private lateinit var btnFoto         : Button
    private lateinit var tvFotoEstado    : TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_devoluciones_form)

        etMercanciaD     = findViewById(R.id.etMercanciaD)
        etDespachosD     = findViewById(R.id.etDespachosD)
        etUsuariosD      = findViewById(R.id.etUsuariosD)
        etFechaD         = findViewById(R.id.etFechaD)
        etMotivo         = findViewById(R.id.etMotivo)
        etEstadoD        = findViewById(R.id.etEstadoD)
        etObservacionesD = findViewById(R.id.etObservacionesD)
        btnFoto          = findViewById(R.id.btnFoto)
        tvFotoEstado     = findViewById(R.id.tvFotoEstado)

        val hoy = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        etFechaD.setText(hoy)

        devolucionExistente = intent.getSerializableExtra("devolucion") as? Devoluciones
        devolucionExistente?.let {
            etMercanciaD.setText(it.numero_remesa)
            etDespachosD.setText(it.despachos_id.toString())
            etUsuariosD.setText(it.usuarios_id.toString())
            etFechaD.setText(it.fecha_devolucion)
            etMotivo.setText(it.motivo_devolucion)
            etEstadoD.setText(it.estado_devolucion)
            etObservacionesD.setText(it.observaciones ?: "")
        }


        btnFoto.setOnClickListener {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(
                    this, arrayOf(Manifest.permission.CAMERA), REQUEST_PERMISSION
                )
            } else {
                abrirCamara()
            }
        }


        findViewById<LinearLayout>(R.id.btnGuardar).setOnClickListener {
            if (etMercanciaD.text.isBlank() || etDespachosD.text.isBlank()) {
                Toast.makeText(this, "Completa mercancía y despacho", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            enviarDevolucion()
        }
    }

    private fun abrirCamara() {
        val intent = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        photoFile = crearArchivoImagen()
        val uri = FileProvider.getUriForFile(
            this,
            "com.example.appinterface.fileprovider",
            photoFile!!
        )
        intent.putExtra(MediaStore.EXTRA_OUTPUT, uri)
        startActivityForResult(intent, REQUEST_CAMERA)
    }

    private fun crearArchivoImagen(): File {
        val timeStamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
        val storageDir = getExternalFilesDir("Pictures")
        return File.createTempFile("JPEG_${timeStamp}_", ".jpg", storageDir)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAMERA && resultCode == RESULT_OK) {
            tvFotoEstado.text = "✓ Foto lista"
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_PERMISSION && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) {
            abrirCamara()
        }
    }

    private fun enviarDevolucion() {
        fun String.toRB(): RequestBody = toRequestBody("text/plain".toMediaTypeOrNull())

        val fotoPart: MultipartBody.Part? = photoFile?.let { file ->
            val optimizada = optimizarImagen(file)
            val rb = optimizada.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData("foto", optimizada.name, rb)
        }

        api.createDevolucion(
            numeroRemesa     = etMercanciaD.text.toString().toRB(),
            despachosId      = etDespachosD.text.toString().toRB(),
            usuariosId       = etUsuariosD.text.toString().toRB(),
            fechaDevolucion  = etFechaD.text.toString().toRB(),
            motivoDevolucion = etMotivo.text.toString().toRB(),
            estadoDevolucion = etEstadoD.text.toString().toRB(),
            observaciones    = etObservacionesD.text.toString().ifBlank { "" }.toRB(),
            foto             = fotoPart
        ).enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@DevolucionFormActivity, "Devolución creada", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    val errorBody = response.errorBody()?.string()
                    Toast.makeText(this@DevolucionFormActivity,
                        "Error ${response.code()} - $errorBody",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                Toast.makeText(this@DevolucionFormActivity, "Error red: ${t.message}", Toast.LENGTH_LONG).show()
            }
        })
    }

    private fun optimizarImagen(file: File): File {
        val options = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeFile(file.absolutePath, options)
        var scale = 1
        while (options.outWidth / scale / 2 >= 1280 && options.outHeight / scale / 2 >= 1280) scale *= 2
        val bitmap = android.graphics.BitmapFactory.decodeFile(
            file.absolutePath,
            android.graphics.BitmapFactory.Options().apply { inSampleSize = scale }
        )
        val out = File(cacheDir, "optimized_${file.name}")
        out.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, it) }
        return out
    }
}