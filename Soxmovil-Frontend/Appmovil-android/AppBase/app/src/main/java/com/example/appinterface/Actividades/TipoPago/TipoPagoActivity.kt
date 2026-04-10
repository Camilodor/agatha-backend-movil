package com.example.appinterface.Actividades.TipoPago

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
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Adapter.TipoPago.TipoPagoAdapter
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Api.TipoPago.ApiTipoPago
import com.example.appinterface.Modelos.TipoPago.TipoPago
import com.example.appinterface.R
import com.google.android.material.snackbar.Snackbar
import retrofit2.Call
import retrofit2.Callback
import retrofit2.Response
import java.io.IOException
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TipoPagoActivity : AppCompatActivity(), TipoPagoAdapter.OnTipopagoClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: TipoPagoAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView

    private val api: ApiTipoPago = RetrofitInstance.apiTipoPago
    private val listaCompleta = mutableListOf<TipoPago>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_tipospago)

        recyclerView = findViewById(R.id.recyclerTipospago)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = TipoPagoAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarTipospago(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }


        findViewById<CardView>(R.id.btnDescargas).setOnClickListener {
            val opciones = arrayOf(" PDF", " Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar tipos de pago")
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
        findViewById<LinearLayout>(R.id.navFiltrar).setOnClickListener {
            // lógica de filtro futura
        }

        cargarTipospago()
    }

    private fun cargarTipospago() {
        api.getTipospago().enqueue(object : Callback<List<TipoPago>> {
            override fun onResponse(call: Call<List<TipoPago>>, response: Response<List<TipoPago>>) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarTipospago(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(this@TipoPagoActivity,
                        "Error al cargar: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<List<TipoPago>>, t: Throwable) {
                Toast.makeText(this@TipoPagoActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filtrarTipospago(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { t ->
                val id     = t.id?.toString() ?: ""
                val nombre = t.nombre.lowercase()
                id.contains(query) || nombre.contains(query.lowercase())
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total tipo${if (total != 1) "s" else ""} de pago en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<TipoPago> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta else adapter.getTiposPago()
    }

    private fun exportarPDF(lista: List<TipoPago>) {
        val doc        = PdfDocument()
        val pageWidth  = 595
        val pageHeight = 842
        val rowHeight  = 26f
        val colWidths  = intArrayOf(60, 280, 110, 110)
        val headers    = arrayOf("ID", "Nombre", "Creado", "Actualizado")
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

        canvas.drawText("Reporte de Tipos de Pago", startX, 40f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} tipo${if (lista.size != 1) "s" else ""}  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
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
        lista.forEachIndexed { idx, t ->
            if (currentY + rowHeight > pageHeight - 30) newPage()
            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }
            val values = arrayOf(
                t.id?.toString() ?: "-",
                t.nombre,
                t.createdAt ?: "-",
                t.updatedAt ?: "-"
            )
            xCol = startX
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
        guardarArchivo("tipospago_${System.currentTimeMillis()}.pdf", "application/pdf") { s -> doc.writeTo(s) }
        doc.close()
    }

    private fun exportarCSV(lista: List<TipoPago>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Nombre,Creado,Actualizado")
        lista.forEach { t ->
            sb.appendLine("${t.id ?: ""},\"${t.nombre}\",\"${t.createdAt ?: ""}\",\"${t.updatedAt ?: ""}\"")
        }
        guardarArchivo("tipospago_${System.currentTimeMillis()}.csv", "text/csv") { stream ->
            stream.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun exportarWord(lista: List<TipoPago>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { t ->
            """<tr>
                <td>${t.id ?: "-"}</td>
                <td>${t.nombre}</td>
                <td>${t.createdAt ?: "-"}</td>
                <td>${t.updatedAt ?: "-"}</td>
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
        <h1>Reporte de Tipos de Pago</h1>
        <p>Total: ${lista.size} tipo${if (lista.size != 1) "s" else ""} &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr><th>ID</th><th>Nombre</th><th>Creado</th><th>Actualizado</th></tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()
        guardarArchivo("tipospago_${System.currentTimeMillis()}.doc", "application/msword") { stream ->
            stream.write(html.toByteArray(Charsets.UTF_8))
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

    override fun onConsultar(tipopago: TipoPago) {
        startActivity(Intent(this, TipoPagoDetalleActivity::class.java).apply {
            putExtra("tipopago", tipopago)
            putExtra("modo", "CONSULTA")
        })
    }
}

