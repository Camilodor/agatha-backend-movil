package com.example.appinterface.Actividades.Entregas

import android.content.ContentValues
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Adapter.Entregas.EntregasAdapter
import com.example.appinterface.Api.Entregas.ApiEntregas
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Entregas.Entregas
import com.example.appinterface.R
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.zxing.integration.android.IntentIntegrator
import okhttp3.ResponseBody
import org.json.JSONObject
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class EntregasActivity : AppCompatActivity(), EntregasAdapter.OnEntregaClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: EntregasAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView
    private lateinit var btnEscanearQR: FloatingActionButton

    private val api: ApiEntregas = RetrofitInstance.apiEntregas
    private val listaCompleta = mutableListOf<Entregas>()

    private val entregaFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val accion = result.data?.getStringExtra("accion") ?: "Entrega guardada"
            cargarEntregas()
            mostrarSnackbarExito(accion)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_entregas)

        recyclerView = findViewById(R.id.recyclerEntregas)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)
        btnEscanearQR = findViewById(R.id.btnEscanearQR)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = EntregasAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter


        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarEntregas(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }
        btnEscanearQR.setOnClickListener {
            iniciarEscaner()
        }



        findViewById<CardView>(R.id.btnNuevoEntrega).setOnClickListener {
            entregaFormLauncher.launch(Intent(this, EntregaFormActivity::class.java))
        }


        findViewById<LinearLayout>(R.id.navExportar).setOnClickListener {
            val opciones = arrayOf(" PDF", " Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar entregas")
                .setItems(opciones) { _, which ->
                    val lista = obtenerListaActual()
                    if (lista.isEmpty()) {
                        Toast.makeText(this, "No hay datos para exportar", Toast.LENGTH_SHORT).show()
                        return@setItems
                    }
                    when (which) {
                        0 -> exportarPDF(lista)
                        1 -> exportarCSV(lista)
                        2 -> exportarWord(lista)
                    }
                }.show()
        }


        findViewById<LinearLayout>(R.id.navInicio).setOnClickListener { finish() }

        cargarEntregas()
    }

    private fun iniciarEscaner() {
        val integrator = IntentIntegrator(this)
        integrator.setPrompt("Escanea el QR del despacho")
        integrator.setBeepEnabled(true)
        integrator.setOrientationLocked(true)
        integrator.initiateScan()
    }
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val result = IntentIntegrator.parseActivityResult(requestCode, resultCode, data)

        if (result != null) {
            if (result.contents != null) {

                Log.d("QR_DEBUG", result.contents)

                try {
                    val contenidoQR = result.contents

                    val json = JSONObject(contenidoQR)
                    val idDespacho = json.getInt("numero_planilla")
                    val mercancias = json.getJSONArray("mercancias")
                    val primeraMercancia = mercancias.getJSONObject(0)
                    val numeroRemesa = primeraMercancia.getString("numero_remesa")
                    val destinatario = primeraMercancia.getJSONObject("destinatario")
                    val nombre = destinatario.getString("nombre")
                    val celular = destinatario.getString("celular")

                    val intent = Intent(this, EntregaFormActivity::class.java)
                    intent.putExtra("DESPACHO_ID", idDespacho)
                    intent.putExtra("NUMERO_REMESA", numeroRemesa)
                    intent.putExtra("NOMBRE_DESTINATARIO", nombre)
                    intent.putExtra("CELULAR_DESTINATARIO", celular)
                    startActivity(intent)

                } catch (e: Exception) {
                    Toast.makeText(this, "QR inválido", Toast.LENGTH_LONG).show()
                }

            }
        }

        super.onActivityResult(requestCode, resultCode, data)
    }


    private fun cargarEntregas() {
        api.getEntregas().enqueue(object : Callback<List<Entregas>> {
            override fun onResponse(call: Call<List<Entregas>>, response: Response<List<Entregas>>) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarEntregas(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(this@EntregasActivity,
                        "Error al cargar: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<List<Entregas>>, t: Throwable) {
                Toast.makeText(this@EntregasActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }


    private fun filtrarEntregas(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { e ->
                val id     = e.id.toString()
                val nombre = e.nombre_recibe.lowercase()
                id.contains(query) || nombre.contains(query.lowercase())
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total entrega${if (total != 1) "s" else ""} en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<Entregas> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta else adapter.getEntregas()
    }


    private fun exportarPDF(lista: List<Entregas>) {
        val doc        = PdfDocument()
        val pageWidth  = 595
        val pageHeight = 842
        val rowHeight  = 26f
        val colWidths  = intArrayOf(35, 60, 60, 140, 90, 90, 70, 50)
        val headers    = arrayOf("ID", "Merc.", "Desp.", "Nombre recibe", "Celular", "Fecha", "Estado", "Usu.")
        val startX     = 15f
        var currentY   = 100f
        var pageIndex  = 1
        var pageInfo   = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
        var page       = doc.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        val paintTitle    = Paint().apply { color = Color.parseColor("#003D3B"); textSize = 18f; isFakeBoldText = true }
        val paintSub      = Paint().apply { color = Color.parseColor("#7A9E9B"); textSize = 10f }
        val paintHeader   = Paint().apply { color = Color.WHITE; textSize = 9f; isFakeBoldText = true }
        val paintCell     = Paint().apply { color = Color.parseColor("#1A2E35"); textSize = 9f }
        val paintHeaderBg = Paint().apply { color = Color.parseColor("#003D3B") }
        val paintRowAlt   = Paint().apply { color = Color.parseColor("#F0F4F8") }
        val paintLine     = Paint().apply { color = Color.parseColor("#D0D9E0"); strokeWidth = 0.5f }

        fun finishPage() {
            val pf = Paint().apply { color = Color.parseColor("#AAAAAA"); textSize = 8f }
            canvas.drawText(
                "Exportado: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}   |   Pág. $pageIndex",
                startX, (pageHeight - 15).toFloat(), pf
            )
            doc.finishPage(page)
        }

        fun newPage() {
            finishPage()
            pageIndex++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
            page = doc.startPage(pageInfo)
            canvas = page.canvas
            currentY = 30f
        }

        canvas.drawText("Reporte de Entregas", startX, 40f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} entregas  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
            startX, 58f, paintSub
        )
        canvas.drawLine(startX, 65f, (pageWidth - startX), 65f, paintLine)


        var xCol = startX
        canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintHeaderBg)
        colWidths.forEachIndexed { i, w ->
            canvas.drawText(headers[i], xCol + 4, currentY + 17f, paintHeader)
            xCol += w
        }
        currentY += rowHeight


        lista.forEachIndexed { idx, e ->
            if (currentY + rowHeight > pageHeight - 30) newPage()
            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }
            val values = arrayOf(
                e.id.toString(),
                e.numero_remesa.toString(),
                e.despachos_id.toString(),
                e.nombre_recibe,
                e.numero_celular_recibe,
                e.fecha_entrega,
                e.estado_entrega,
                e.usuarios_id.toString()
            )
            xCol = startX.toInt().toFloat()
            values.forEachIndexed { i, v ->
                val maxChars = (colWidths[i] / 6).coerceAtLeast(4)
                val display  = if (v.length > maxChars) v.take(maxChars - 1) + "…" else v
                canvas.drawText(display, xCol + 4f, currentY + 17f, paintCell)
                xCol += colWidths[i]
            }
            canvas.drawLine(startX, currentY + rowHeight, (pageWidth - startX).toFloat(), currentY + rowHeight, paintLine)
            currentY += rowHeight
        }

        finishPage()
        guardarArchivo("entregas_${System.currentTimeMillis()}.pdf", "application/pdf") { s -> doc.writeTo(s) }
        doc.close()
    }


    private fun exportarCSV(lista: List<Entregas>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Mercancía ID,Despacho ID,Usuario ID,Nombre recibe,Celular,Fecha entrega,Estado,Observaciones")
        lista.forEach { e ->
            sb.appendLine("${e.id},${e.numero_remesa},${e.despachos_id},${e.usuarios_id}," +
                    "\"${e.nombre_recibe}\",\"${e.numero_celular_recibe}\",\"${e.fecha_entrega}\"," +
                    "\"${e.estado_entrega}\",\"${e.observaciones ?: ""}\"")
        }
        guardarArchivo("entregas_${System.currentTimeMillis()}.csv", "text/csv") { s ->
            s.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun exportarWord(lista: List<Entregas>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { e ->
            """<tr>
                <td>${e.id}</td><td>${e.numero_remesa}</td><td>${e.despachos_id}</td>
                <td>${e.nombre_recibe}</td><td>${e.numero_celular_recibe}</td>
                <td>${e.fecha_entrega}</td><td>${e.estado_entrega}</td>
                <td>${e.observaciones ?: "-"}</td>
            </tr>"""
        }
        val html = """
        <html xmlns:o='urn:schemas-microsoft-com:office:office'
              xmlns:w='urn:schemas-microsoft-com:office:word'
              xmlns='http://www.w3.org/TR/REC-html40'>
        <head><meta charset='UTF-8'>
        <style>
            body { font-family: Calibri, Arial, sans-serif; font-size: 11pt; }
            h1   { color: #003D3B; font-size: 18pt; }
            p    { color: #7A9E9B; font-size: 10pt; }
            table { border-collapse: collapse; width: 100%; margin-top: 12pt; }
            th { background-color: #003D3B; color: white; padding: 6px 10px; font-size: 9pt; text-align: left; }
            td { padding: 5px 10px; font-size: 9pt; border-bottom: 1px solid #D0D9E0; }
            tr:nth-child(even) td { background-color: #F0F4F8; }
        </style></head>
        <body>
        <h1>Reporte de Entregas</h1>
        <p>Total: ${lista.size} entregas &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr><th>ID</th><th>Merc. ID</th><th>Desp. ID</th><th>Nombre recibe</th>
                <th>Celular</th><th>Fecha</th><th>Estado</th><th>Observaciones</th></tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()
        guardarArchivo("entregas_${System.currentTimeMillis()}.doc", "application/msword") { s ->
            s.write(html.toByteArray(Charsets.UTF_8))
        }
    }

    private fun guardarArchivo(nombre: String, mimeType: String, escribir: (OutputStream) -> Unit) {
        try {
            val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, nombre)
                    put(MediaStore.Downloads.MIME_TYPE, mimeType)
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                }
                contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
            } else {
                val dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                dir.mkdirs()
                android.net.Uri.fromFile(java.io.File(dir, nombre))
            }
            uri?.let {
                contentResolver.openOutputStream(it)?.use { stream -> escribir(stream) }
                mostrarSnackbarExito("✓ Guardado en Descargas: $nombre")
            } ?: Toast.makeText(this, "No se pudo crear el archivo", Toast.LENGTH_SHORT).show()
        } catch (e: IOException) {
            Toast.makeText(this, "Error al exportar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun mostrarSnackbarExito(mensaje: String) {
        val rootView = findViewById<View>(android.R.id.content)
        val snackbar = Snackbar.make(rootView, mensaje, Snackbar.LENGTH_LONG)
        val textView = snackbar.view.findViewById<TextView>(com.google.android.material.R.id.snackbar_text)
        textView.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check, 0, 0, 0)
        textView.compoundDrawablePadding = 16
        snackbar.show()
    }

    override fun onConsultar(entrega: Entregas) {
        startActivity(Intent(this, EntregaDetalleActivity::class.java).apply {
            putExtra("entrega", entrega)
            putExtra("modo", "CONSULTA")
        })
    }

    override fun onEditar(entrega: Entregas) {
        entregaFormLauncher.launch(Intent(this, EntregaFormActivity::class.java).apply {
            putExtra("entrega", entrega)
        })
    }

    override fun onEliminar(entrega: Entregas) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Eliminar entrega")
            .setMessage("¿Seguro que deseas eliminar la entrega #${entrega.id} de ${entrega.nombre_recibe}?")
            .setPositiveButton("Eliminar") { _, _ ->
                api.deleteEntrega(entrega.id).enqueue(object : Callback<ResponseBody> {
                    override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                        if (response.isSuccessful) {
                            listaCompleta.removeAll { it.id == entrega.id }
                            filtrarEntregas(etBuscar.text.toString().trim())
                            mostrarSnackbarExito("Entrega eliminada")
                        }
                    }
                    override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                        Toast.makeText(this@EntregasActivity, "Error eliminando", Toast.LENGTH_SHORT).show()
                    }
                })
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}