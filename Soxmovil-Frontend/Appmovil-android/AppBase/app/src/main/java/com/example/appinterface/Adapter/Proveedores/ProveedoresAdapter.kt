package com.example.appinterface.Adapter.Proveedores

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.Proveedores.Proveedores
import com.example.appinterface.R

class ProveedoresAdapter(
    private val proveedores: MutableList<Proveedores>,
    private val listener: OnProveedorClickListener
) : RecyclerView.Adapter<ProveedoresAdapter.ProveedorViewHolder>() {

    fun getProveedores(): List<Proveedores> = proveedores

    interface OnProveedorClickListener {
        fun onConsultar(proveedor: Proveedores)
        fun onEditar(proveedor: Proveedores)
        fun onEliminar(proveedor: Proveedores)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ProveedorViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_proveedores, parent, false)
        return ProveedorViewHolder(view)
    }

    override fun onBindViewHolder(holder: ProveedorViewHolder, position: Int) {
        val proveedor = proveedores[position]

        holder.tvInicial.text    = proveedor.nombre.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
        holder.tvId.text         = proveedor.id.toString()
        holder.tvNombres.text    = proveedor.nombre
        holder.tvUsuariosP.text  = "Usuario #${proveedor.usuarios_id}"
        holder.tvDescripcionP.text = proveedor.descripcion ?: "Sin descripción"

        holder.bind(proveedor, listener)
    }

    override fun getItemCount(): Int = proveedores.size

    fun updateData(newList: List<Proveedores>) {
        proveedores.clear()
        proveedores.addAll(newList)
        notifyDataSetChanged()
        Log.d("ProveedoresAdapter", "Total: ${proveedores.size}")
    }

    class ProveedorViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvInicial     : TextView    = itemView.findViewById(R.id.tvInicial)
        val tvId          : TextView    = itemView.findViewById(R.id.tvId)
        val tvNombres     : TextView    = itemView.findViewById(R.id.tvNombres)
        val tvUsuariosP   : TextView    = itemView.findViewById(R.id.tvUsuariosP)
        val tvDescripcionP: TextView    = itemView.findViewById(R.id.tvDescripcionP)
        val btnEditarP    : FrameLayout = itemView.findViewById(R.id.btnEditarP)
        val btnEliminarP  : FrameLayout = itemView.findViewById(R.id.btnEliminarP)
        val rowLayout     : CardView    = itemView.findViewById(R.id.rowLayout)

        fun bind(proveedor: Proveedores, listener: OnProveedorClickListener) {
            rowLayout.setOnClickListener {
                listener.onConsultar(proveedor)
            }
            btnEditarP.setOnClickListener {
                listener.onEditar(proveedor)
            }
            btnEliminarP.setOnClickListener {
                listener.onEliminar(proveedor)
            }
        }
    }
}