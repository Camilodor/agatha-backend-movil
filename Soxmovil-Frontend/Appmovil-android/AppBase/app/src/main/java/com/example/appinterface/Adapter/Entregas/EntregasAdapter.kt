package com.example.appinterface.Adapter.Entregas

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.Entregas.Entregas
import com.example.appinterface.R

class EntregasAdapter(
    private val entregas: MutableList<Entregas>,
    private val listener: OnEntregaClickListener
) : RecyclerView.Adapter<EntregasAdapter.EntregaViewHolder>() {

    fun getEntregas(): List<Entregas> = entregas

    interface OnEntregaClickListener {
        fun onConsultar(entregas: Entregas)
        fun onEditar(entregas: Entregas)
        fun onEliminar(entregas: Entregas)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): EntregaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_entregas, parent, false)
        return EntregaViewHolder(view)
    }

    override fun onBindViewHolder(holder: EntregaViewHolder, position: Int) {
        val entrega = entregas[position]

        holder.tvId.text          = entrega.id.toString()
        holder.tvMercanciaE.text  = "#${entrega.numero_remesa}"
        holder.tvDespachosE.text  = "#${entrega.despachos_id}"
        holder.tvUsuariosE.text   = "#${entrega.usuarios_id}"

        holder.bind(entrega, listener)
    }

    override fun getItemCount(): Int = entregas.size

    fun updateData(newList: List<Entregas>) {
        entregas.clear()
        entregas.addAll(newList)
        notifyDataSetChanged()
        Log.d("EntregasAdapter", "Total: ${entregas.size}")
    }

    class EntregaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvId         : TextView    = itemView.findViewById(R.id.tvId)
        val tvMercanciaE : TextView    = itemView.findViewById(R.id.tvMercanciaE)
        val tvDespachosE : TextView    = itemView.findViewById(R.id.tvDespachosE)
        val tvUsuariosE  : TextView    = itemView.findViewById(R.id.tvUsuariosE)
        val btnEditarE   : FrameLayout = itemView.findViewById(R.id.btnEditarE)
        val btnEliminarE : FrameLayout = itemView.findViewById(R.id.btnEliminarE)
        val rowLayout    : CardView    = itemView.findViewById(R.id.rowLayout)

        fun bind(entrega: Entregas, listener: OnEntregaClickListener) {
            rowLayout.setOnClickListener {
                Log.d("EntregasAdapter", "Consultar entrega ID: ${entrega.id}")
                listener.onConsultar(entrega)
            }
            btnEditarE.setOnClickListener {
                Log.d("EntregasAdapter", "Editar entrega ID: ${entrega.id}")
                listener.onEditar(entrega)
            }
            btnEliminarE.setOnClickListener {
                Log.d("EntregasAdapter", "Eliminar entrega ID: ${entrega.id}")
                listener.onEliminar(entrega)
            }
        }
    }
}