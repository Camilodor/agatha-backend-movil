package com.example.appinterface.Actividades.Mercancias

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
import com.example.appinterface.Adapter.Mercancias.MercanciasAdapter
import com.example.appinterface.Api.Mercancias.ApiMercancias
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Mercancias.Mercancias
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

class MercanciasActivity : AppCompatActivity(), MercanciasAdapter.OnMercanciaClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: MercanciasAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView

    private val api: ApiMercancias = RetrofitInstance.apiMercancias
    private val listaCompleta = mutableListOf<Mercancias>()

    private val mercanciaFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val accion = result.data?.getStringExtra("accion") ?: "Mercancía guardada"
            cargarMercancias()
            mostrarSnackbarExito(accion)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_mercancias)

        recyclerView = findViewById(R.id.recyclerMercancias)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = MercanciasAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarMercancias(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }

        findViewById<CardView>(R.id.btnNuevaMercancia).setOnClickListener {
            mercanciaFormLauncher.launch(Intent(this, MercanciaFormActivity::class.java))
        }


        findViewById<LinearLayout>(R.id.navExportar).setOnClickListener {
            val opciones = arrayOf(" PDF", " Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar mercancías")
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

        cargarMercancias()
    }

    // ── Carga desde API ───────────────────────────────────────────────────
    private fun cargarMercancias() {
        api.getMercancias().enqueue(object : Callback<List<Mercancias>> {
            override fun onResponse(call: Call<List<Mercancias>>, response: Response<List<Mercancias>>) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarMercancias(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(this@MercanciasActivity,
                        "Error al cargar: ${response.code()}", Toast.LENGTH_SHORT).show()
                }
            }
            override fun onFailure(call: Call<List<Mercancias>>, t: Throwable) {
                Toast.makeText(this@MercanciasActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    // ── Filtro en tiempo real ─────────────────────────────────────────────
    private fun filtrarMercancias(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { m ->
                val remesa = m.numero_remesa.lowercase()
                val id     = m.id?.toString() ?: ""
                remesa.contains(query.lowercase()) || id.contains(query)
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total mercancía${if (total != 1) "s" else ""} en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<Mercancias> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta else adapter.getMercancias()
    }

    // ── Exportar PDF ──────────────────────────────────────────────────────
    private fun exportarPDF(lista: List<Mercancias>) {
        val doc        = PdfDocument()
        val pageWidth  = 842  // A4 horizontal para caber más columnas
        val pageHeight = 595
        val rowHeight  = 24f
        // ID | Remesa | Origen | Destino | Remitente | Destinatario | Total | Peso | Uds
        val colWidths  = intArrayOf(35, 100, 90, 90, 120, 120, 80, 55, 40)
        val headers    = arrayOf("ID", "Remesa", "Origen", "Destino", "Remitente", "Destinatario", "Total $", "Peso", "Uds")
        val startX     = 15f
        var currentY   = 90f
        var pageIndex  = 1
        var pageInfo   = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
        var page       = doc.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        val paintTitle    = Paint().apply { color = Color.parseColor("#003D3B"); textSize = 16f; isFakeBoldText = true }
        val paintSub      = Paint().apply { color = Color.parseColor("#7A9E9B"); textSize = 9f }
        val paintHeader   = Paint().apply { color = Color.WHITE; textSize = 8f; isFakeBoldText = true }
        val paintCell     = Paint().apply { color = Color.parseColor("#1A2E35"); textSize = 8f }
        val paintHeaderBg = Paint().apply { color = Color.parseColor("#003D3B") }
        val paintRowAlt   = Paint().apply { color = Color.parseColor("#F0F4F8") }
        val paintLine     = Paint().apply { color = Color.parseColor("#D0D9E0"); strokeWidth = 0.5f }

        fun finishPage() {
            val pf = Paint().apply { color = Color.parseColor("#AAAAAA"); textSize = 7f }
            canvas.drawText(
                "Exportado: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}   |   Pág. $pageIndex",
                startX, (pageHeight - 10).toFloat(), pf
            )
            doc.finishPage(page)
        }

        fun newPage() {
            finishPage()
            pageIndex++
            pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
            page = doc.startPage(pageInfo)
            canvas = page.canvas
            currentY = 25f
        }

        canvas.drawText("Reporte de Mercancías", startX, 30f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} mercancías  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
            startX, 46f, paintSub
        )
        canvas.drawLine(startX, 52f, (pageWidth - startX), 52f, paintLine)

        // Encabezados
        var xCol = startX
        canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintHeaderBg)
        colWidths.forEachIndexed { i, w ->
            canvas.drawText(headers[i], xCol + 3, currentY + 16f, paintHeader)
            xCol += w
        }
        currentY += rowHeight

        // Filas
        lista.forEachIndexed { idx, m ->
            if (currentY + rowHeight > pageHeight - 20) newPage()
            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }
            val values = arrayOf(
                m.id?.toString() ?: "-",
                m.numero_remesa,
                m.origen_mercancia,
                m.destino_mercancia,
                m.nombre_remitente,
                m.nombre_destinatario,
                m.valor_total.toString(),
                m.peso.toString(),
                m.unidades.toString()
            )
            xCol = startX.toInt().toFloat()
            values.forEachIndexed { i, v ->
                val maxChars = (colWidths[i] / 5).coerceAtLeast(4)
                val display  = if (v.length > maxChars) v.take(maxChars - 1) + "…" else v
                canvas.drawText(display, xCol + 3f, currentY + 16f, paintCell)
                xCol += colWidths[i]
            }
            canvas.drawLine(startX, currentY + rowHeight, (pageWidth - startX).toFloat(), currentY + rowHeight, paintLine)
            currentY += rowHeight
        }

        finishPage()
        guardarArchivo("mercancias_${System.currentTimeMillis()}.pdf", "application/pdf") { s -> doc.writeTo(s) }
        doc.close()
    }

    // ── Exportar CSV ──────────────────────────────────────────────────────
    private fun exportarCSV(lista: List<Mercancias>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Remesa,Fecha,Origen,Destino,Remitente,Doc.Remitente,Destinatario,Doc.Destinatario,V.Declarado,V.Flete,V.Total,Peso,Unidades,TipoPago")
        lista.forEach { m ->
            sb.appendLine("${m.id ?: ""},\"${m.numero_remesa}\",\"${m.fecha_ingreso}\",\"${m.origen_mercancia}\",\"${m.destino_mercancia}\"," +
                    "\"${m.nombre_remitente}\",\"${m.documento_remitente}\",\"${m.nombre_destinatario}\",\"${m.documento_destinatario}\"," +
                    "${m.valor_declarado},${m.valor_flete},${m.valor_total},${m.peso},${m.unidades},${m.tipo_pago_id}")
        }
        guardarArchivo("mercancias_${System.currentTimeMillis()}.csv", "text/csv") { s ->
            s.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }


    private fun exportarWord(lista: List<Mercancias>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { m ->
            """<tr>
                <td>${m.id ?: "-"}</td><td>${m.numero_remesa}</td><td>${m.fecha_ingreso}</td>
                <td>${m.origen_mercancia}</td><td>${m.destino_mercancia}</td>
                <td>${m.nombre_remitente}</td><td>${m.nombre_destinatario}</td>
                <td>${m.valor_total}</td><td>${m.peso}</td><td>${m.unidades}</td>
            </tr>"""
        }
        val html = """
        <html xmlns:o='urn:schemas-microsoft-com:office:office'
              xmlns:w='urn:schemas-microsoft-com:office:word'
              xmlns='http://www.w3.org/TR/REC-html40'>
        <head><meta charset='UTF-8'>
        <style>
            body { font-family: Calibri, Arial, sans-serif; font-size: 10pt; }
            h1   { color: #003D3B; font-size: 16pt; }
            p    { color: #7A9E9B; font-size: 9pt; }
            table { border-collapse: collapse; width: 100%; margin-top: 10pt; }
            th { background-color: #003D3B; color: white; padding: 5px 8px; font-size: 8pt; text-align: left; }
            td { padding: 4px 8px; font-size: 8pt; border-bottom: 1px solid #D0D9E0; }
            tr:nth-child(even) td { background-color: #F0F4F8; }
        </style></head>
        <body>
        <h1>Reporte de Mercancías</h1>
        <p>Total: ${lista.size} mercancías &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr><th>ID</th><th>Remesa</th><th>Fecha</th><th>Origen</th><th>Destino</th>
                <th>Remitente</th><th>Destinatario</th><th>Total $</th><th>Peso</th><th>Uds</th></tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()
        guardarArchivo("mercancias_${System.currentTimeMillis()}.doc", "application/msword") { s ->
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


    override fun onConsultar(mercancia: Mercancias) {
        startActivity(Intent(this, MercanciaDetalleActivity::class.java).apply {
            putExtra("mercancia", mercancia)
            putExtra("modo", "CONSULTA")
        })
    }

    override fun onEditar(mercancia: Mercancias) {
        mercanciaFormLauncher.launch(Intent(this, MercanciaFormActivity::class.java).apply {
            putExtra("mercancia", mercancia)
        })
    }

    override fun onEliminar(mercancia: Mercancias) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Eliminar mercancía")
            .setMessage("¿Seguro que deseas eliminar la remesa ${mercancia.numero_remesa}?")
            .setPositiveButton("Eliminar") { _, _ ->
                mercancia.id?.let { id ->
                    api.deleteMercancia(id).enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                listaCompleta.removeAll { it.id == mercancia.id }
                                filtrarMercancias(etBuscar.text.toString().trim())
                                mostrarSnackbarExito("Mercancía eliminada")
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Toast.makeText(this@MercanciasActivity, "Error eliminando", Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}