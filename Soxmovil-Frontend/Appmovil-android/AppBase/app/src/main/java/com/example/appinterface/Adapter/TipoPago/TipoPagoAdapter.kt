package com.example.appinterface.Adapter.TipoPago

import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import com.example.appinterface.Modelos.TipoPago.TipoPago
import com.example.appinterface.R

class TipoPagoAdapter(
    private val tipospago: MutableList<TipoPago>,
    private val listener: OnTipopagoClickListener
) : RecyclerView.Adapter<TipoPagoAdapter.TipopagoViewHolder>() {

    fun getTiposPago(): List<TipoPago> = tipospago

    interface OnTipopagoClickListener {
        fun onConsultar(tipopago: TipoPago)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): TipopagoViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_tipospago, parent, false)
        return TipopagoViewHolder(view)
    }

    override fun onBindViewHolder(holder: TipopagoViewHolder, position: Int) {
        val tipopago = tipospago[position]

        holder.tvId.text       = tipopago.id.toString()
        holder.tvNombresP.text = tipopago.nombre

        holder.bind(tipopago, listener)
    }

    override fun getItemCount(): Int = tipospago.size

    fun updateData(newList: List<TipoPago>) {
        tipospago.clear()
        tipospago.addAll(newList)
        notifyDataSetChanged()
        Log.d("TipoPagoAdapter", "Total: ${tipospago.size}")
    }

    class TipopagoViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {

        val tvId      : TextView = itemView.findViewById(R.id.tvId)
        val tvNombresP: TextView = itemView.findViewById(R.id.tvNombresP)
        val rowLayout : CardView = itemView.findViewById(R.id.rowLayout)

        fun bind(tipopago: TipoPago, listener: OnTipopagoClickListener) {
            rowLayout.setOnClickListener {
                Log.d("TipoPagoAdapter", "Consultar tipo pago ID: ${tipopago.id}")
                listener.onConsultar(tipopago)
            }
        }
    }
}