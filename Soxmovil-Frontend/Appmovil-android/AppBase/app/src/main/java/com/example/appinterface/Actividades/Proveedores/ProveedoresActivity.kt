package com.example.appinterface.Actividades.Proveedores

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
import com.example.appinterface.Adapter.Proveedores.ProveedoresAdapter
import com.example.appinterface.Api.Proveedores.ApiProveedores
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Modelos.Proveedores.Proveedores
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

class ProveedoresActivity : AppCompatActivity(), ProveedoresAdapter.OnProveedorClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: ProveedoresAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView

    private val api: ApiProveedores = RetrofitInstance.apiProveedores

    private val listaCompleta = mutableListOf<Proveedores>()

    private val proveedorFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val accion = result.data?.getStringExtra("accion") ?: "Proveedor guardado"
            cargarProveedores()
            mostrarSnackbarExito(accion)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_proveedores)

        recyclerView = findViewById(R.id.recyclerProveedores)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = ProveedoresAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarProveedores(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }
        findViewById<CardView>(R.id.btnNuevoProveedor).setOnClickListener {
            val intent = Intent(this, ProveedorFormActivity::class.java)
            proveedorFormLauncher.launch(intent)
        }


        findViewById<LinearLayout>(R.id.navExportar).setOnClickListener {
            val opciones = arrayOf("PDF", " Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar proveedores")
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
                }
                .show()
        }

        findViewById<LinearLayout>(R.id.navInicio).setOnClickListener {
            finish()
        }

        cargarProveedores()
    }

    private fun cargarProveedores() {
        api.getProveedores().enqueue(object : Callback<List<Proveedores>> {
            override fun onResponse(
                call: Call<List<Proveedores>>,
                response: Response<List<Proveedores>>
            ) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarProveedores(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(
                        this@ProveedoresActivity,
                        "Error al cargar proveedores: ${response.code()}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(call: Call<List<Proveedores>>, t: Throwable) {
                Toast.makeText(this@ProveedoresActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filtrarProveedores(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { p ->
                val nombre = p.nombre.lowercase()
                val id     = p.id?.toString() ?: ""
                nombre.contains(query.lowercase()) || id.contains(query)
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total proveedor${if (total != 1) "es" else ""} en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<Proveedores> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta else adapter.getProveedores()
    }

    private fun exportarPDF(lista: List<Proveedores>) {
        val doc        = PdfDocument()
        val pageWidth  = 595
        val pageHeight = 842
        val rowHeight  = 28f
        val colWidths  = intArrayOf(40, 200, 180, 115)
        val headers    = arrayOf("ID", "Nombre", "Descripción", "Usuario ID")
        val startX     = 20f
        var currentY   = 110f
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

        canvas.drawText("Reporte de Proveedores", startX, 40f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} proveedores  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
            startX, 58f, paintSub
        )
        canvas.drawLine(startX, 65f, (pageWidth - startX), 65f, paintLine)

        var xCol = startX
        canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintHeaderBg)
        colWidths.forEachIndexed { i, w ->
            canvas.drawText(headers[i], xCol + 4, currentY + 18f, paintHeader)
            xCol += w
        }
        currentY += rowHeight

        lista.forEachIndexed { idx, p ->
            if (currentY + rowHeight > pageHeight - 30) newPage()

            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }

            val values = arrayOf(
                p.id?.toString() ?: "-",
                p.nombre ?: "-",
                p.descripcion ?: "-",
                p.usuarios_id.toString()
            )
            xCol = startX.toInt().toFloat()
            values.forEachIndexed { i, v ->
                val maxChars = (colWidths[i] / 6).coerceAtLeast(4)
                val display = if (v.length > maxChars) v.take(maxChars - 1) + "…" else v
                canvas.drawText(display, xCol + 4f, currentY + 18f, paintCell)
                xCol += colWidths[i]
            }
            canvas.drawLine(startX, currentY + rowHeight, (pageWidth - startX).toFloat(), currentY + rowHeight, paintLine)
            currentY += rowHeight
        }

        finishPage()

        val filename = "proveedores_${System.currentTimeMillis()}.pdf"
        guardarArchivo(filename, "application/pdf") { stream -> doc.writeTo(stream) }
        doc.close()
    }

    private fun exportarCSV(lista: List<Proveedores>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Nombre,Descripción,Usuario ID")
        lista.forEach { p ->
            sb.appendLine("${p.id ?: ""},\"${p.nombre}\",\"${p.descripcion}\",${p.usuarios_id}")
        }
        guardarArchivo("proveedores_${System.currentTimeMillis()}.csv", "text/csv") { stream ->
            stream.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun exportarWord(lista: List<Proveedores>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { p ->
            """<tr>
                <td>${p.id ?: "-"}</td>
                <td>${p.nombre}</td>
                <td>${p.descripcion}</td>
                <td>${p.usuarios_id}</td>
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
        <h1>Reporte de Proveedores</h1>
        <p>Total: ${lista.size} proveedores &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr><th>ID</th><th>Nombre</th><th>Descripción</th><th>Usuario ID</th></tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()

        guardarArchivo("proveedores_${System.currentTimeMillis()}.doc", "application/msword") { stream ->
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
        val textView = snackbar.view.findViewById<TextView>(
            com.google.android.material.R.id.snackbar_text
        )
        textView.setCompoundDrawablesWithIntrinsicBounds(R.drawable.ic_check, 0, 0, 0)
        textView.compoundDrawablePadding = 16
        snackbar.show()
    }

    override fun onConsultar(proveedor: Proveedores) {
        val intent = Intent(this, ProveedorDetalleActivity::class.java)
        intent.putExtra("proveedor", proveedor)
        intent.putExtra("modo", "CONSULTA")
        startActivity(intent)
    }

    override fun onEditar(proveedor: Proveedores) {
        val intent = Intent(this, ProveedorFormActivity::class.java)
        intent.putExtra("proveedor", proveedor)
        proveedorFormLauncher.launch(intent)
    }

    override fun onEliminar(proveedor: Proveedores) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Eliminar proveedor")
            .setMessage("¿Seguro que deseas eliminar a ${proveedor.nombre}?")
            .setPositiveButton("Eliminar") { _, _ ->
                proveedor.id?.let { id ->
                    api.deleteProveedor(id).enqueue(object : Callback<ResponseBody> {
                        override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                            if (response.isSuccessful) {
                                listaCompleta.removeAll { it.id == proveedor.id }
                                filtrarProveedores(etBuscar.text.toString().trim())
                                mostrarSnackbarExito("Proveedor eliminado")
                            }
                        }
                        override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                            Toast.makeText(this@ProveedoresActivity, "Error eliminando", Toast.LENGTH_SHORT).show()
                        }
                    })
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}