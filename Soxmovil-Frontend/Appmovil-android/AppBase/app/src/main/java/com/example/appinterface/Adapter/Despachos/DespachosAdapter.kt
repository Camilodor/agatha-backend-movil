package com.example.appinterface.Adapter.Despachos

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.Despachos.Despachos
import com.example.appinterface.R

class DespachosAdapter(
    private val despachos: MutableList<Despachos>,
    private val listener: OnDespachoClickListener
) : RecyclerView.Adapter<DespachosAdapter.DespachoViewHolder>() {

    fun getDespachos(): List<Despachos> = despachos

    interface OnDespachoClickListener {
        fun onConsultar(despacho: Despachos)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): DespachoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_despachos, parent, false)
        return DespachoViewHolder(view)
    }

    override fun onBindViewHolder(holder: DespachoViewHolder, position: Int) {
        val despacho = despachos[position]

        holder.tvId.text         = despacho.id.toString()
        holder.tvUsuariosH.text  = "#${despacho.usuarios_id}"
        holder.tvTipopagoH.text  = despacho.tipo_pago_id.toString()

        holder.bind(despacho, listener)
    }

    override fun getItemCount(): Int = despachos.size

    fun updateData(newList: List<Despachos>) {
        despachos.clear()
        despachos.addAll(newList)
        notifyDataSetChanged()
        Log.d("DespachosAdapter", "Total: ${despachos.size}")
    }

    class DespachoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvId         : TextView = itemView.findViewById(R.id.tvId)
        val tvUsuariosH  : TextView = itemView.findViewById(R.id.tvUsuariosH)
        val tvTipopagoH  : TextView = itemView.findViewById(R.id.tvTipopagoH)
        val rowLayout    : CardView = itemView.findViewById(R.id.rowLayout)

        fun bind(despacho: Despachos, listener: OnDespachoClickListener) {
            rowLayout.setOnClickListener {
                Log.d("DespachosAdapter", "Consultar despacho ID: ${despacho.id}")
                listener.onConsultar(despacho)
            }
        }
    }
}