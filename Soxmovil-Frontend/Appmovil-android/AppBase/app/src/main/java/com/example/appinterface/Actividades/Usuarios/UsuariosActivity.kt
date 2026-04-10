package com.example.appinterface.Actividades.Usuarios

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
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.R
import com.example.appinterface.Actividades.Usuarios.UsuarioDetalleActivity
import com.example.appinterface.Actividades.Usuarios.UsuarioFormActivity
import com.example.appinterface.Api.RetrofitInstance
import com.example.appinterface.Api.Usuario.ApiUsuarios
import com.example.appinterface.Adapter.Usuarios.UsuariosAdapter
import com.example.appinterface.Modelos.Usuarios.Usuarios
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

class UsuariosActivity : AppCompatActivity(), UsuariosAdapter.OnUsuarioClickListener {

    private lateinit var recyclerView: RecyclerView
    private lateinit var adapter: UsuariosAdapter
    private lateinit var etBuscar: EditText
    private lateinit var btnLimpiar: ImageView
    private lateinit var tvContador: TextView

    private val api: ApiUsuarios = RetrofitInstance.apiUsuarios

    // Lista completa sin filtrar (fuente de verdad)
    private val listaCompleta = mutableListOf<Usuarios>()

    private val usuarioFormLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val accion = result.data?.getStringExtra("accion") ?: "Usuario guardado"
            cargarUsuarios()
            mostrarSnackbarExito(accion)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_usuarios)

        recyclerView = findViewById(R.id.recyclerUsuarios)
        etBuscar     = findViewById(R.id.etBuscar)
        btnLimpiar   = findViewById(R.id.btnLimpiarBusqueda)
        tvContador   = findViewById(R.id.tvContador)

        recyclerView.layoutManager = LinearLayoutManager(this)
        adapter = UsuariosAdapter(mutableListOf(), this)
        recyclerView.adapter = adapter

        etBuscar.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                val query = s?.toString()?.trim() ?: ""
                btnLimpiar.visibility = if (query.isNotEmpty()) View.VISIBLE else View.GONE
                filtrarUsuarios(query)
            }
        })

        btnLimpiar.setOnClickListener {
            etBuscar.setText("")
            etBuscar.clearFocus()
        }

        findViewById<CardView>(R.id.btnNuevoUsuario).setOnClickListener {
            val intent = Intent(this, UsuarioFormActivity::class.java)
            usuarioFormLauncher.launch(intent)
        }


        findViewById<android.widget.LinearLayout>(R.id.navExportar).setOnClickListener {
            val opciones = arrayOf(" PDF", " Excel (CSV)", " Word (HTML)")
            android.app.AlertDialog.Builder(this)
                .setTitle("Exportar usuarios")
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


        findViewById<android.widget.LinearLayout>(R.id.navInicio).setOnClickListener {
            finish()
        }

        cargarUsuarios()
    }


    private fun cargarUsuarios() {
        api.getUsuarios().enqueue(object : Callback<List<Usuarios>> {
            override fun onResponse(
                call: Call<List<Usuarios>>,
                response: Response<List<Usuarios>>
            ) {
                if (response.isSuccessful) {
                    listaCompleta.clear()
                    listaCompleta.addAll(response.body() ?: emptyList())
                    filtrarUsuarios(etBuscar.text.toString().trim())
                } else {
                    Toast.makeText(
                        this@UsuariosActivity,
                        "Error al cargar usuarios: ${response.code()}",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

            override fun onFailure(call: Call<List<Usuarios>>, t: Throwable) {
                Toast.makeText(this@UsuariosActivity, "Error: ${t.message}", Toast.LENGTH_SHORT).show()
            }
        })
    }

    private fun filtrarUsuarios(query: String) {
        val filtrada = if (query.isEmpty()) {
            listaCompleta
        } else {
            listaCompleta.filter { u ->
                val nombreCompleto = "${u.nombres} ${u.apellidos}".lowercase()
                val cedula = u.numero_documento.toString()
                val usuario = u.nombre_usuario.lowercase()
                nombreCompleto.contains(query.lowercase()) ||
                        cedula.contains(query) ||
                        usuario.contains(query.lowercase())
            }
        }
        adapter.updateData(filtrada)
        actualizarContador(filtrada.size, listaCompleta.size, query)
    }

    private fun actualizarContador(filtrados: Int, total: Int, query: String) {
        tvContador.text = if (query.isEmpty()) {
            "$total usuario${if (total != 1) "s" else ""} en total"
        } else {
            "$filtrados resultado${if (filtrados != 1) "s" else ""} de $total"
        }
    }

    private fun obtenerListaActual(): List<Usuarios> {
        val query = etBuscar.text.toString().trim()
        return if (query.isEmpty()) listaCompleta
        else adapter.getUsuarios()
    }

    private fun exportarPDF(lista: List<Usuarios>) {
        val doc = PdfDocument()
        val pageWidth  = 595
        val pageHeight = 842
        val rowHeight  = 28f
        val colWidths  = intArrayOf(35, 90, 130, 130, 100, 80)
        val headers    = arrayOf("ID", "Usuario", "Nombres", "Apellidos", "Documento", "Rol")
        val startX     = 20f
        var currentY   = 110f
        var pageIndex  = 1
        var pageInfo   = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex).create()
        var page       = doc.startPage(pageInfo)
        var canvas: Canvas = page.canvas

        val paintTitle = Paint().apply {
            color = Color.parseColor("#003D3B")
            textSize = 18f
            isFakeBoldText = true
        }
        val paintSub = Paint().apply {
            color = Color.parseColor("#7A9E9B")
            textSize = 10f
        }
        val paintHeader = Paint().apply {
            color = Color.WHITE
            textSize = 9f
            isFakeBoldText = true
        }
        val paintCell = Paint().apply {
            color = Color.parseColor("#1A2E35")
            textSize = 9f
        }
        val paintCellAlt = Paint().apply {
            color = Color.parseColor("#1A2E35")
            textSize = 9f
        }
        val paintHeaderBg = Paint().apply { color = Color.parseColor("#003D3B") }
        val paintRowAlt   = Paint().apply { color = Color.parseColor("#F0F4F8") }
        val paintLine     = Paint().apply {
            color = Color.parseColor("#D0D9E0")
            strokeWidth = 0.5f
        }

        fun finishPage() {
            val paintFooter = Paint().apply { color = Color.parseColor("#AAAAAA"); textSize = 8f }
            canvas.drawText(
                "Exportado: ${SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())}   |   Pág. $pageIndex",
                startX, (pageHeight - 15).toFloat(), paintFooter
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


        canvas.drawText("Reporte de Usuarios", startX, 40f, paintTitle)
        canvas.drawText(
            "Total: ${lista.size} usuarios  •  ${SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()).format(Date())}",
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


        lista.forEachIndexed { idx, u ->
            if (currentY + rowHeight > pageHeight - 30) newPage()

            if (idx % 2 == 1) {
                canvas.drawRect(startX, currentY, (pageWidth - startX).toFloat(), currentY + rowHeight, paintRowAlt)
            }

            val values = arrayOf(
                u.id.toString(),
                u.nombre_usuario,
                u.nombres,
                u.apellidos,
                u.numero_documento.toString(),
                u.tipo_rol_id.toString()
            )
            xCol = startX
            values.forEachIndexed { i, v ->
                val paint = if (idx % 2 == 0) paintCell else paintCellAlt
                val maxChars = (colWidths[i] / 6).coerceAtLeast(4)
                val display = if (v.length > maxChars) v.take(maxChars - 1) + "…" else v
                canvas.drawText(display, xCol + 4f, currentY + 18f, paint)
                xCol += colWidths[i]
            }
            canvas.drawLine(startX, currentY + rowHeight, (pageWidth - startX).toFloat(), currentY + rowHeight, paintLine)
            currentY += rowHeight
        }

        finishPage()

        val filename = "usuarios_${System.currentTimeMillis()}.pdf"
        guardarArchivo(filename, "application/pdf", "pdf") { stream ->
            doc.writeTo(stream)
        }
        doc.close()
    }

    private fun exportarCSV(lista: List<Usuarios>) {
        val sb = StringBuilder()
        sb.appendLine("ID,Usuario,Nombres,Apellidos,Documento,Celular,Email,Ciudad,Rol")
        lista.forEach { u ->
            sb.appendLine("${u.id},\"${u.nombre_usuario}\",\"${u.nombres}\",\"${u.apellidos}\",${u.numero_documento},\"${u.celular ?: ""}\",\"${u.email}\",\"${u.ciudad}\",${u.tipo_rol_id}")
        }

        val filename = "usuarios_${System.currentTimeMillis()}.csv"
        guardarArchivo(filename, "text/csv", "csv") { stream ->
            stream.write(sb.toString().toByteArray(Charsets.UTF_8))
        }
    }

    private fun exportarWord(lista: List<Usuarios>) {
        val fecha = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date())
        val filas = lista.joinToString("") { u ->
            """
            <tr>
                <td>${u.id}</td>
                <td>${u.nombre_usuario}</td>
                <td>${u.nombres}</td>
                <td>${u.apellidos}</td>
                <td>${u.numero_documento}</td>
                <td>${u.celular ?: "-"}</td>
                <td>${u.email}</td>
                <td>${u.ciudad}</td>
                <td>${u.tipo_rol_id}</td>
            </tr>
            """.trimIndent()
        }

        val html = """
        <html xmlns:o='urn:schemas-microsoft-com:office:office'
              xmlns:w='urn:schemas-microsoft-com:office:word'
              xmlns='http://www.w3.org/TR/REC-html40'>
        <head><meta charset='UTF-8'>
        <style>
            body { font-family: Calibri, Arial, sans-serif; font-size: 11pt; }
            h1 { color: #003D3B; font-size: 18pt; }
            p  { color: #7A9E9B; font-size: 10pt; }
            table { border-collapse: collapse; width: 100%; margin-top: 12pt; }
            th { background-color: #003D3B; color: white; padding: 6px 10px; font-size: 9pt; text-align: left; }
            td { padding: 5px 10px; font-size: 9pt; border-bottom: 1px solid #D0D9E0; }
            tr:nth-child(even) td { background-color: #F0F4F8; }
        </style></head>
        <body>
        <h1>Reporte de Usuarios</h1>
        <p>Total: ${lista.size} usuarios &nbsp;•&nbsp; Generado: $fecha</p>
        <table>
            <tr>
                <th>ID</th><th>Usuario</th><th>Nombres</th><th>Apellidos</th>
                <th>Documento</th><th>Celular</th><th>Email</th><th>Ciudad</th><th>Rol</th>
            </tr>
            $filas
        </table>
        </body></html>
        """.trimIndent()

        val filename = "usuarios_${System.currentTimeMillis()}.doc"
        guardarArchivo(filename, "application/msword", "doc") { stream ->
            stream.write(html.toByteArray(Charsets.UTF_8))
        }
    }


    private fun guardarArchivo(
        nombre: String,
        mimeType: String,
        subcarpeta: String,
        escribir: (OutputStream) -> Unit
    ) {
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
                val file = java.io.File(dir, nombre)
                android.net.Uri.fromFile(file)
            }

            uri?.let {
                contentResolver.openOutputStream(it)?.use { stream -> escribir(stream) }
                mostrarSnackbarExito("✓ Guardado en Descargas: $nombre")
            } ?: Toast.makeText(this, "No se pudo crear el archivo", Toast.LENGTH_SHORT).show()

        } catch (e: IOException) {
            Toast.makeText(this, "Error al exportar: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    // ── Snackbar ──────────────────────────────────────────────────────────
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

    // ── Listeners del adapter ─────────────────────────────────────────────
    override fun onConsultar(usuario: Usuarios) {
        val intent = Intent(this, UsuarioDetalleActivity::class.java)
        intent.putExtra("usuario", usuario)
        intent.putExtra("modo", "CONSULTA")
        startActivity(intent)
    }

    override fun onEditar(usuario: Usuarios) {
        val intent = Intent(this, UsuarioFormActivity::class.java)
        intent.putExtra("usuario", usuario)
        usuarioFormLauncher.launch(intent)
    }

    override fun onEliminar(usuario: Usuarios) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Eliminar usuario")
            .setMessage("¿Seguro que deseas eliminar a ${usuario.nombres} ${usuario.apellidos}?")
            .setPositiveButton("Eliminar") { _, _ ->
                api.deleteUsuario(usuario.id).enqueue(object : Callback<ResponseBody> {
                    override fun onResponse(call: Call<ResponseBody>, response: Response<ResponseBody>) {
                        if (response.isSuccessful) {
                            listaCompleta.removeAll { it.id == usuario.id }
                            filtrarUsuarios(etBuscar.text.toString().trim())
                            mostrarSnackbarExito("Usuario eliminado")
                        }
                    }
                    override fun onFailure(call: Call<ResponseBody>, t: Throwable) {
                        Toast.makeText(this@UsuariosActivity, "Error eliminando", Toast.LENGTH_SHORT).show()
                    }
                })
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}