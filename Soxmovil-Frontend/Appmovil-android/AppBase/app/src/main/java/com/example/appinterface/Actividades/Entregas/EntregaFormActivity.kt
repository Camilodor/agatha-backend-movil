package com.example.appinterface.Actividades.Entregas

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.example.appinterface.Api.Entregas.ApiEntregas
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.R
import com.example.appinterface.Modelos.Entregas.Entregas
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

class EntregaFormActivity : AppCompatActivity() {

    private val api: ApiEntregas = RetrofitInstance.apiEntregas
    private var entregaExistente: Entregas? = null
    private var photoFile: File? = null

    private val REQUEST_CAMERA     = 1
    private val REQUEST_PERMISSION = 100

    private lateinit var etNumeroRemesa    : EditText
    private lateinit var etDespachosE    : EditText
    private lateinit var etUsuariosE     : EditText
    private lateinit var etNombres       : EditText
    private lateinit var etCelularE      : EditText
    private lateinit var etFecha         : EditText
    private lateinit var etEstado        : EditText
    private lateinit var etObservaciones : EditText
    private lateinit var btnFoto         : Button
    private lateinit var tvFotoEstado    : TextView
    @SuppressLint("MissingInflatedId")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entrega_form)

        etNumeroRemesa    = findViewById(R.id.etNumeroRemesa)
        etDespachosE    = findViewById(R.id.etDespachosE)
        etUsuariosE     = findViewById(R.id.etUsuariosE)
        etNombres       = findViewById(R.id.etNombres)
        etCelularE      = findViewById(R.id.etCelularE)
        etFecha         = findViewById(R.id.etFecha)
        etEstado        = findViewById(R.id.etEstado)
        etObservaciones = findViewById(R.id.etObservaciones)
        btnFoto         = findViewById(R.id.btnFoto)
        tvFotoEstado    = findViewById(R.id.tvFotoEstado)

        val despachoIdDesdeQR = intent.getIntExtra("DESPACHO_ID", 0)
        if (despachoIdDesdeQR != 0) {
            etDespachosE.setText(despachoIdDesdeQR.toString())
        }
        val remesaDesdeQR = intent.getStringExtra("NUMERO_REMESA")

        if (remesaDesdeQR != null) {
            etNumeroRemesa.setText(remesaDesdeQR)
        }
        val nombreDesdeQR = intent.getStringExtra("NOMBRE_DESTINATARIO")
        if (nombreDesdeQR != null) {
            etNombres.setText(nombreDesdeQR)
        }
        val celularDesdeQR = intent.getStringExtra("CELULAR_DESTINATARIO")
        if (celularDesdeQR != null) {
            etCelularE.setText(celularDesdeQR)
        }

        entregaExistente = intent.getSerializableExtra("entrega") as? Entregas
        entregaExistente?.let {
            etNumeroRemesa.setText(it.numero_remesa)
            etDespachosE.setText(it.despachos_id.toString())
            etUsuariosE.setText(it.usuarios_id.toString())
            etNombres.setText(it.nombre_recibe)
            etCelularE.setText(it.numero_celular_recibe)
            etFecha.setText(it.fecha_entrega)
            etEstado.setText(it.estado_entrega)
            etObservaciones.setText(it.observaciones)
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
            if (etNumeroRemesa.text.isBlank() || etDespachosE.text.isBlank() || etUsuariosE.text.isBlank()) {
                Toast.makeText(this, "Completa mercancía, despacho y usuario", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            enviarEntrega()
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


    private fun enviarEntrega() {
        fun String.toRB(): RequestBody = toRequestBody("text/plain".toMediaTypeOrNull())

        val fotoPart: MultipartBody.Part? = photoFile?.let { file ->
            val optimizada = optimizarImagen(file)
            val rb = optimizada.asRequestBody("image/jpeg".toMediaTypeOrNull())
            MultipartBody.Part.createFormData("foto", optimizada.name, rb)
        }

        api.createEntrega(
            numeroRemesa  = etNumeroRemesa.text.toString().toRB(),
            despachosId   = etDespachosE.text.toString().toRB(),
            usuariosId    = etUsuariosE.text.toString().toRB(),
            nombreRecibe  = etNombres.text.toString().toRB(),
            numeroCelular = etCelularE.text.toString().toRB(),
            fechaEntrega  = etFecha.text.toString().toRB(),
            estadoEntrega = etEstado.text.toString().toRB(),
            observaciones = (etObservaciones.text.toString().ifBlank { "" }).toRB(),
            foto          = fotoPart
        ).enqueue(object : Callback<ResponseBody> {
            override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                if (response.isSuccessful) {
                    Toast.makeText(this@EntregaFormActivity, "Entrega creada", Toast.LENGTH_SHORT).show()
                    setResult(RESULT_OK)
                    finish()
                } else {
                    Toast.makeText(this@EntregaFormActivity, "Error ${response.code()}", Toast.LENGTH_LONG).show()
                }
            }
            override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                Toast.makeText(this@EntregaFormActivity, "Error red: ${t.message}", Toast.LENGTH_LONG).show()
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