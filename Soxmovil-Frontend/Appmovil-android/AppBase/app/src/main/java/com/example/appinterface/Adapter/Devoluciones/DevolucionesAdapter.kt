package com.example.appinterface.Adapter.Devoluciones

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.Devoluciones.Devoluciones
import com.example.appinterface.R

class DevolucionesAdapter(
    private val devoluciones: MutableList<Devoluciones>,
    private val listener: OnDevolucionClickListener
) : RecyclerView.Adapter<DevolucionesAdapter.DevolucionViewHolder>() {

    fun getDevoluciones(): List<Devoluciones> = devoluciones

    interface OnDevolucionClickListener {
        fun onConsultar(devolucion: Devoluciones)
        fun onEditar(devolucion: Devoluciones)
        fun onEliminar(devolucion: Devoluciones)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DevolucionViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_devoluciones, parent, false)
        return DevolucionViewHolder(view)
    }

    override fun onBindViewHolder(holder: DevolucionViewHolder, position: Int) {
        val devolucion = devoluciones[position]

        holder.tvId.text         = devolucion.id.toString()
        holder.tvMercanciaD.text = "#${devolucion.numero_remesa}"
        holder.tvDespachosD.text = "#${devolucion.despachos_id}"
        holder.tvUsuariosD.text  = "#${devolucion.usuarios_id}"

        holder.bind(devolucion, listener)
    }

    override fun getItemCount(): Int = devoluciones.size

    fun updateData(newList: List<Devoluciones>) {
        devoluciones.clear()
        devoluciones.addAll(newList)
        notifyDataSetChanged()
        Log.d("DevolucionesAdapter", "Total: ${devoluciones.size}")
    }

    class DevolucionViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvId         : TextView    = itemView.findViewById(R.id.tvId)
        val tvMercanciaD : TextView    = itemView.findViewById(R.id.tvMercanciaD)
        val tvDespachosD : TextView    = itemView.findViewById(R.id.tvDespachosD)
        val tvUsuariosD  : TextView    = itemView.findViewById(R.id.tvUsuariosD)
        val btnEditarD   : FrameLayout = itemView.findViewById(R.id.btnEditarD)
        val btnEliminarD : FrameLayout = itemView.findViewById(R.id.btnEliminarD)
        val rowLayout    : CardView    = itemView.findViewById(R.id.rowLayout)

        fun bind(devolucion: Devoluciones, listener: OnDevolucionClickListener) {
            rowLayout.setOnClickListener {
                Log.d("DevolucionesAdapter", "Consultar devolucion ID: ${devolucion.id}")
                listener.onConsultar(devolucion)
            }
            btnEditarD.setOnClickListener {
                Log.d("DevolucionesAdapter", "Editar devolucion ID: ${devolucion.id}")
                listener.onEditar(devolucion)
            }
            btnEliminarD.setOnClickListener {
                Log.d("DevolucionesAdapter", "Eliminar devolucion ID: ${devolucion.id}")
                listener.onEliminar(devolucion)
            }
        }
    }
}