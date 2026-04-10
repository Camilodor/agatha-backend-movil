package com.example.appinterface.Actividades.Devoluciones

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
import com.example.appinterface.Adapter.Devoluciones.DevolucionesAdapter
import com.example.appinterface.Api.Devoluciones.ApiDevoluciones
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Devoluciones.Devoluciones
import com.example.appinterface.R
import com.google.android.material.snackbar.Snackbar
import okhttp3.ResponseBody
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DevolucionesActivity : AppCompatActivity(), DevolucionesAdapter.OnDevolucionClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DevolucionesAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView

    private val api: ApiDevoluciones = RetrofitInstance.apiDevoluciones
    private val listaCompleta = mutableListOf<Devoluciones>()

    private val devolucionFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val accion = result.data?.getStringExtra("accion") ?: "Devolución guardada"
            cargarDevoluciones()
            mostrarSnackbarExito(accion)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_devoluciones)

        recyclerView = findViewById(R.id.recyclerDevoluciones)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = DevolucionesAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter


        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarDevoluciones(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }

        findViewById<CardView>(R.id.btnNuevoDevolucion).setOnClickListener {
            devolucionFormLauncher.launch(Intent(this, DevolucionFormActivity::class.java))
        }

        findViewById<LinearLayout>(R.id.navExportar).setOnClickListener {
            val opciones = arrayOf(" PDF", " Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar devoluciones")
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

        cargarDevoluciones()
    }

    private fun cargarDevoluciones() {
        api.getDevoluciones().enqueue(object : Callback<List<Devoluciones>> {
            override fun onResponse(call: Call<List<Devoluciones>>, response: Response<List<Devoluciones>>) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarDevoluciones(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(this@DevolucionesActivity,
                        "Error al cargar: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<List<Devoluciones>>, t: Throwable) {
                Toast.makeText(this@DevolucionesActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filtrarDevoluciones(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { d ->
                val id     = d.id?.toString() ?: ""
                val motivo = d.motivo_devolucion.lowercase()
                id.contains(query) || motivo.contains(query.lowercase())
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total devolución${if (total != 1) "es" else ""} en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<Devoluciones> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta else adapter.getDevoluciones()
    }

    private fun exportarPDF(lista: List<Devoluciones>) {
        val doc        = PdfDocument()
        val pageWidth  = 595
        val pageHeight = 842
        val rowHeight  = 26f
        val colWidths  = intArrayOf(35, 65, 65, 65, 85, 120, 80, 80)
        val headers    = arrayOf("ID", "Rem.", "Desp.", "Usu.", "Fecha", "Motivo", "Estado", "Obs.")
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

        canvas.drawText("Reporte de Devoluciones", startX, 40f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} devoluciones  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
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


        lista.forEachIndexed { idx, d ->
            if (currentY + rowHeight > pageHeight - 30) newPage()
            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }
            val values = arrayOf(
                d.id?.toString() ?: "-",
                d.numero_remesa,
                d.despachos_id.toString(),
                d.usuarios_id.toString(),
                d.fecha_devolucion,
                d.motivo_devolucion,
                d.estado_devolucion,
                d.observaciones ?: "-"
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
        guardarArchivo("devoluciones_${System.currentTimeMillis()}.pdf", "application/pdf") { s -> doc.writeTo(s) }
        doc.close()
    }


    private fun exportarCSV(lista: List<Devoluciones>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Numero Remesa,Despacho ID,Usuario ID,Fecha,Motivo,Estado,Observaciones")
        lista.forEach { d ->
            sb.appendLine("${d.id ?: ""},${d.numero_remesa},${d.despachos_id},${d.usuarios_id}," +
                    "\"${d.fecha_devolucion}\",\"${d.motivo_devolucion}\",\"${d.estado_devolucion}\"," +
                    "\"${d.observaciones ?: ""}\"")
        }
        guardarArchivo("devoluciones_${System.currentTimeMillis()}.csv", "text/csv") { s ->
            s.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }


    private fun exportarWord(lista: List<Devoluciones>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { d ->
            """<tr>
                <td>${d.id ?: "-"}</td><td>${d.numero_remesa}</td><td>${d.despachos_id}</td>
                <td>${d.usuarios_id}</td><td>${d.fecha_devolucion}</td>
                <td>${d.motivo_devolucion}</td><td>${d.estado_devolucion}</td>
                <td>${d.observaciones ?: "-"}</td>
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
        <h1>Reporte de Devoluciones</h1>
        <p>Total: ${lista.size} devoluciones &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr><th>ID</th><th>Rem. ID</th><th>Desp. ID</th><th>Usu. ID</th>
                <th>Fecha</th><th>Motivo</th><th>Estado</th><th>Observaciones</th></tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()
        guardarArchivo("devoluciones_${System.currentTimeMillis()}.doc", "application/msword") { s ->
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

    override fun onConsultar(devolucion: Devoluciones) {
        startActivity(Intent(this, DevolucionDetalleActivity::class.java).apply {
            putExtra("devolucion", devolucion)
            putExtra("modo", "CONSULTA")
        })
    }

    override fun onEditar(devolucion: Devoluciones) {
        devolucionFormLauncher.launch(Intent(this, DevolucionFormActivity::class.java).apply {
            putExtra("devolucion", devolucion)
        })
    }

    override fun onEliminar(devolucion: Devoluciones) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Eliminar devolución")
            .setMessage("¿Seguro que deseas eliminar la devolución #${devolucion.id}?")
            .setPositiveButton("Eliminar") { _, _ ->
                devolucion.id?.let { id ->
                    api.deleteDevolucion(id).enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                listaCompleta.removeAll { it.id == devolucion.id }
                                filtrarDevoluciones(etBuscar.text.toString().trim())
                                mostrarSnackbarExito("Devolución eliminada")
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Toast.makeText(this@DevolucionesActivity, "Error eliminando", Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
