package com.example.appinterface.Adapter.Seguimientos

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.Seguimientos.Seguimientos
import com.example.appinterface.R

class SeguimientosAdapter(
    private val seguimientos: MutableList<Seguimientos>,
    private val listener: OnSeguimientoClickListener
) : RecyclerView.Adapter<SeguimientosAdapter.SeguimientoViewHolder>() {

    fun getSeguimientos(): List<Seguimientos> = seguimientos

    interface OnSeguimientoClickListener {
        fun onConsultar(seguimiento: Seguimientos)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): SeguimientoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_seguimientos, parent, false)
        return SeguimientoViewHolder(view)
    }

    override fun onBindViewHolder(holder: SeguimientoViewHolder, position: Int) {
        val seguimiento = seguimientos[position]

        holder.tvId.text             = seguimiento.id.toString()
        holder.tvMercanciaS.text     = "#${seguimiento.mercancias_id}"
        holder.tvEstadoS.text        = seguimiento.estado
        holder.tvObservacionesS.text =if (seguimiento.observaciones.isNullOrBlank())
            "Sin observaciones"
        else
            seguimiento.observaciones

        holder.bind(seguimiento, listener)
    }

    override fun getItemCount(): Int = seguimientos.size

    fun updateData(newList: List<Seguimientos>) {
        seguimientos.clear()
        seguimientos.addAll(newList)
        notifyDataSetChanged()
        Log.d("SeguimientosAdapter", "Total: ${seguimientos.size}")
    }

    class SeguimientoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvId             : TextView = itemView.findViewById(R.id.tvId)
        val tvMercanciaS     : TextView = itemView.findViewById(R.id.tvMercanciaS)
        val tvEstadoS        : TextView = itemView.findViewById(R.id.tvEstadoS)
        val tvObservacionesS : TextView = itemView.findViewById(R.id.tvObservacionesS)
        val rowLayout        : CardView = itemView.findViewById(R.id.rowLayout)

        fun bind(seguimiento: Seguimientos, listener: OnSeguimientoClickListener) {
            rowLayout.setOnClickListener {
                Log.d("SeguimientosAdapter", "Consultar seguimiento ID: ${seguimiento.id}")
                listener.onConsultar(seguimiento)
            }
        }
    }
}