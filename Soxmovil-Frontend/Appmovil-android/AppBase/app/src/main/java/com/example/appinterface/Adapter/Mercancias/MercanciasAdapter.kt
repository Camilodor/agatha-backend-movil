package com.example.appinterface.Adapter.Mercancias

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.Mercancias.Mercancias
import com.example.appinterface.R

class MercanciasAdapter(
    private val mercancias: MutableList<Mercancias>,
    private val listener: OnMercanciaClickListener
) : RecyclerView.Adapter<MercanciasAdapter.MercanciaViewHolder>() {

    fun getMercancias(): List<Mercancias> = mercancias

    interface OnMercanciaClickListener {
        fun onConsultar(mercancias: Mercancias)
        fun onEditar(mercancias: Mercancias)
        fun onEliminar(mercancias: Mercancias)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MercanciaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_mercancias, parent, false)
        return MercanciaViewHolder(view)
    }

    override fun onBindViewHolder(holder: MercanciaViewHolder, position: Int) {
        val mercancia = mercancias[position]

        holder.tvId.text         = mercancia.id.toString()
        holder.tvRemesa.text     = mercancia.numero_remesa
        holder.tvProveedores.text = "#${mercancia.proveedores_id}"
        holder.tvUsuariosM.text  = "#${mercancia.usuarios_id}"

        holder.bind(mercancia, listener)
    }

    override fun getItemCount(): Int = mercancias.size

    fun updateData(newList: List<Mercancias>) {
        mercancias.clear()
        mercancias.addAll(newList)
        notifyDataSetChanged()
        Log.d("MercanciasAdapter", "Total: ${mercancias.size}")
    }

    class MercanciaViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvId          : TextView    = itemView.findViewById(R.id.tvId)
        val tvRemesa      : TextView    = itemView.findViewById(R.id.tvRemesa)
        val tvProveedores : TextView    = itemView.findViewById(R.id.tvProveedores)
        val tvUsuariosM   : TextView    = itemView.findViewById(R.id.tvUsuariosM)
        val btnEditarM    : FrameLayout = itemView.findViewById(R.id.btnEditarM)
        val btnEliminarM  : FrameLayout = itemView.findViewById(R.id.btnEliminarM)
        val rowLayout     : CardView    = itemView.findViewById(R.id.rowLayout)

        fun bind(mercancia: Mercancias, listener: OnMercanciaClickListener) {
            rowLayout.setOnClickListener {
                listener.onConsultar(mercancia)
            }
            btnEditarM.setOnClickListener {
                listener.onEditar(mercancia)
            }
            btnEliminarM.setOnClickListener {
                listener.onEliminar(mercancia)
            }
        }
    }
}