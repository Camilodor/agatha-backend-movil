package com.example.appinterface.Adapter.Usuarios

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.R
import com.example.appinterface.Modelos.Usuarios.Usuarios

class UsuariosAdapter(
    private val usuarios: MutableList<Usuarios>,
    private val listener: OnUsuarioClickListener
) : RecyclerView.Adapter<UsuariosAdapter.UsuarioViewHolder>() {

    fun getUsuarios(): List<Usuarios> = usuarios

    interface OnUsuarioClickListener {
        fun onConsultar(usuario: Usuarios)
        fun onEditar(usuario: Usuarios)
        fun onEliminar(usuario: Usuarios)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UsuarioViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_usuarios, parent, false)
        return UsuarioViewHolder(view)
    }

    override fun onBindViewHolder(holder: UsuarioViewHolder, position: Int) {
        val usuario = usuarios[position]

        holder.tvInicial.text =
            usuario.nombres.firstOrNull()?.uppercaseChar()?.toString() ?: "?"

        holder.tvId.text       = usuario.id.toString()
        holder.tvUsuario.text  = "@${usuario.nombre_usuario}"
        holder.tvNombres.text  = "${usuario.nombres} ${usuario.apellidos}"
        holder.tvDocumento.text = usuario.numero_documento.toString()

        holder.bind(usuario, listener)
    }

    override fun getItemCount(): Int = usuarios.size

    fun updateData(newList: List<Usuarios>) {
        usuarios.clear()
        usuarios.addAll(newList)
        notifyDataSetChanged()
        Log.d("UsuariosAdapter", "Lista actualizada. Total: ${usuarios.size}")
    }

    class UsuarioViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {


        val tvInicial   : TextView   = itemView.findViewById(R.id.tvInicial)
        val tvId        : TextView   = itemView.findViewById(R.id.tvId)
        val tvUsuario   : TextView   = itemView.findViewById(R.id.tvUsuario)
        val tvNombres   : TextView   = itemView.findViewById(R.id.tvNombres)
        val tvDocumento : TextView   = itemView.findViewById(R.id.tvDocumento)
        val btnEditar   : FrameLayout = itemView.findViewById(R.id.btnEditar)
        val btnEliminar : FrameLayout = itemView.findViewById(R.id.btnEliminar)
        val rowLayout   : CardView   = itemView.findViewById(R.id.rowLayout)

        fun bind(usuario: Usuarios, listener: OnUsuarioClickListener) {


            rowLayout.setOnClickListener {
                Log.d("UsuariosAdapter", "Consultar usuario ID: ${usuario.id}")
                listener.onConsultar(usuario)
            }


            btnEditar.setOnClickListener {
                Log.d("UsuariosAdapter", "Editar usuario ID: ${usuario.id}")
                listener.onEditar(usuario)
            }


            btnEliminar.setOnClickListener {
                Log.d("UsuariosAdapter", "Eliminar usuario ID: ${usuario.id}")
                listener.onEliminar(usuario)
            }
        }
    }
}