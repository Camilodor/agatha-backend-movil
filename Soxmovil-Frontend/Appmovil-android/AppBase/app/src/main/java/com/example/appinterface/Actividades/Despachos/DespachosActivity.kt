package com.example.appinterface.Actividades.Despachos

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
import com.example.appinterface.Adapter.Despachos.DespachosAdapter
import com.example.appinterface.Api.Despachos.ApiDespachos
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Despachos.Despachos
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

class DespachosActivity : AppCompatActivity(), DespachosAdapter.OnDespachoClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: DespachosAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView

    private val api: ApiDespachos = RetrofitInstance.apiDespachos
    private val listaCompleta = mutableListOf<Despachos>()

    private val despachoFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val accion = result.data?.getStringExtra("accion") ?: "Despacho guardado"
            cargarDespachos()
            mostrarSnackbarExito(accion)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_depachos)

        recyclerView = findViewById(R.id.recyclerDespachos)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = DespachosAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter

        // ── Búsqueda en tiempo real ──────────────────────────────────────
        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarDespachos(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }

        // ── Exportar (botón central) ──────────────────────────────────────
        findViewById<CardView>(R.id.btnDescargas).setOnClickListener {
            val opciones = arrayOf(" PDF", "Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar despachos")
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

        // ── Inicio ───────────────────────────────────────────────────────
        findViewById<LinearLayout>(R.id.navInicio).setOnClickListener { finish() }

        // ── Filtrar (placeholder) ─────────────────────────────────────────
        findViewById<LinearLayout>(R.id.navFiltrar).setOnClickListener {
            // lógica de filtro futura
        }

        cargarDespachos()
    }

    // ── Carga desde API ───────────────────────────────────────────────────
    private fun cargarDespachos() {
        api.getDespachos().enqueue(object : Callback<List<Despachos>> {
            override fun onResponse(call: Call<List<Despachos>>, response: Response<List<Despachos>>) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarDespachos(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(this@DespachosActivity,
                        "Error al cargar: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<List<Despachos>>, t: Throwable) {
                Toast.makeText(this@DespachosActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // ── Filtro en tiempo real por ID o ID mercancía ───────────────────────
    private fun filtrarDespachos(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { d ->
                val id = d.id?.toString() ?: ""
                id.contains(query)
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total despacho${if (total != 1) "s" else ""} en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<Despachos> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta else adapter.getDespachos()
    }

    // ── Exportar PDF ──────────────────────────────────────────────────────
    private fun exportarPDF(lista: List<Despachos>) {
        val doc        = PdfDocument()
        val pageWidth  = 595
        val pageHeight = 842
        val rowHeight  = 26f
        val colWidths  = intArrayOf(40, 70, 60, 60, 80, 90, 90, 70)
        val headers    = arrayOf("ID",  "Veh.ID", "Usu.ID", "Tipo Pago", "Fecha", "Negociación", "Saldo")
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

        canvas.drawText("Reporte de Despachos", startX, 40f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} despachos  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
            startX, 58f, paintSub
        )
        canvas.drawLine(startX, 65f, (pageWidth - startX), 65f, paintLine)

        // Encabezados
        var xCol = startX
        canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintHeaderBg)
        colWidths.forEachIndexed { i, w ->
            canvas.drawText(headers[i], xCol + 4, currentY + 17f, paintHeader)
            xCol += w
        }
        currentY += rowHeight

        // Filas
        lista.forEachIndexed { idx, d ->
            if (currentY + rowHeight > pageHeight - 30) newPage()
            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }
            val values = arrayOf(
                d.id?.toString() ?: "-",
                d.vehiculos_id.toString(),
                d.usuarios_id.toString(),
                d.tipo_pago_id.toString(),
                d.fecha_despacho,
                d.negociacion.toString(),
                d.saldo.toString()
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
        guardarArchivo("despachos_${System.currentTimeMillis()}.pdf", "application/pdf") { s -> doc.writeTo(s) }
        doc.close()
    }

    // ── Exportar CSV ──────────────────────────────────────────────────────
    private fun exportarCSV(lista: List<Despachos>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Vehículo ID,Usuario ID,Tipo Pago,Fecha,Negociación,Anticipo,Saldo,Observaciones")
        lista.forEach { d ->
            sb.appendLine("${d.id ?: ""},${d.vehiculos_id},${d.usuarios_id}," +
                    "${d.tipo_pago_id},\"${d.fecha_despacho}\",${d.negociacion},${d.anticipo}," +
                    "${d.saldo},\"${d.observaciones_mer ?: ""}\"")
        }
        guardarArchivo("despachos_${System.currentTimeMillis()}.csv", "text/csv") { s ->
            s.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    // ── Exportar Word (HTML) ──────────────────────────────────────────────
    private fun exportarWord(lista: List<Despachos>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { d ->
            """<tr>
                <td>${d.id ?: "-"}</td><td>${d.vehiculos_id}</td>
                <td>${d.usuarios_id}</td><td>${d.tipo_pago_id}</td><td>${d.fecha_despacho}</td>
                <td>${d.negociacion}</td><td>${d.anticipo}</td><td>${d.saldo}</td>
                <td>${d.observaciones_mer ?: "-"}</td>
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
        <h1>Reporte de Despachos</h1>
        <p>Total: ${lista.size} despachos &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr><th>ID</th><th>Veh. ID</th><th>Usu. ID</th><th>Tipo Pago</th>
                <th>Fecha</th><th>Negociación</th><th>Anticipo</th><th>Saldo</th><th>Observaciones</th></tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()
        guardarArchivo("despachos_${System.currentTimeMillis()}.doc", "application/msword") { s ->
            s.write(html.toByteArray(Charsets.UTF_8))
        }
    }

    // ── Helper guardar archivo ────────────────────────────────────────────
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

    override fun onConsultar(despacho: Despachos) {
        startActivity(Intent(this, DespachoDetalleActivity::class.java).apply {
            putExtra("despacho", despacho)
            putExtra("modo", "CONSULTA")
        })
    }
}
