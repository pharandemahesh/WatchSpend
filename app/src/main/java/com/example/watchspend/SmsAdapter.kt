package com.example.watchspend

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Sms(val sender: String, val body: String, val date: Long)

// Hierarchy Classes
data class DateGroup(
    val dateLabel: String,
    val totalAmount: Double,
    val senderGroups: List<SenderGroup>,
    var isExpanded: Boolean = false
)

data class SenderGroup(
    val senderName: String,
    val totalAmount: Double,
    val messages: List<Sms>,
    var isExpanded: Boolean = false
)

// Flat List Item wrapper for RecyclerView
sealed class ListItem {
    data class DateHeader(val group: DateGroup) : ListItem()
    data class SenderHeader(val group: SenderGroup) : ListItem()
    data class SmsItem(val sms: Sms) : ListItem()
}

class SmsAdapter(private var dateGroups: List<DateGroup>) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private val visibleList = ArrayList<ListItem>()
    private val VIEW_TYPE_DATE_HEADER = 0
    private val VIEW_TYPE_SENDER_HEADER = 1
    private val VIEW_TYPE_ITEM = 2

    init {
        rebuildVisibleList()
    }

    private fun rebuildVisibleList() {
        visibleList.clear()
        for (dateGroup in dateGroups) {
            visibleList.add(ListItem.DateHeader(dateGroup))
            if (dateGroup.isExpanded) {
                for (senderGroup in dateGroup.senderGroups) {
                    visibleList.add(ListItem.SenderHeader(senderGroup))
                    if (senderGroup.isExpanded) {
                        for (sms in senderGroup.messages) {
                            visibleList.add(ListItem.SmsItem(sms))
                        }
                    }
                }
            }
        }
        notifyDataSetChanged()
    }
    
    fun updateData(newGroups: List<DateGroup>) {
        dateGroups = newGroups
        rebuildVisibleList()
    }

    override fun getItemViewType(position: Int): Int {
        return when (visibleList[position]) {
            is ListItem.DateHeader -> VIEW_TYPE_DATE_HEADER
            is ListItem.SenderHeader -> VIEW_TYPE_SENDER_HEADER
            is ListItem.SmsItem -> VIEW_TYPE_ITEM
        }
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val inflater = LayoutInflater.from(parent.context)
        return when (viewType) {
            VIEW_TYPE_DATE_HEADER -> {
                val view = inflater.inflate(R.layout.item_date_header, parent, false)
                DateHeaderViewHolder(view)
            }
            VIEW_TYPE_SENDER_HEADER -> {
                val view = inflater.inflate(R.layout.item_sender_header, parent, false)
                SenderHeaderViewHolder(view)
            }
            else -> {
                val view = inflater.inflate(R.layout.item_sms, parent, false)
                SmsViewHolder(view)
            }
        }
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = visibleList[position]) {
            is ListItem.DateHeader -> {
                val h = holder as DateHeaderViewHolder
                val group = item.group
                val formattedTotal = if (group.totalAmount % 1 == 0.0) group.totalAmount.toInt().toString() else String.format("%.2f", group.totalAmount)
                h.textHeaderDate.text = group.dateLabel
                h.textHeaderAmount.text = "Rs. $formattedTotal"
                h.imageExpand.rotation = if (group.isExpanded) 180f else 0f
                
                h.itemView.setOnClickListener {
                    group.isExpanded = !group.isExpanded
                    rebuildVisibleList()
                }
            }
            is ListItem.SenderHeader -> {
                val h = holder as SenderHeaderViewHolder
                val group = item.group
                val formattedTotal = if (group.totalAmount % 1 == 0.0) group.totalAmount.toInt().toString() else String.format("%.2f", group.totalAmount)
                h.textSenderHeader.text = group.senderName
                h.textSenderAmount.text = "Rs. $formattedTotal"
                h.imageExpand.rotation = if (group.isExpanded) 180f else 0f
                
                h.itemView.setOnClickListener {
                    group.isExpanded = !group.isExpanded
                    rebuildVisibleList()
                }
            }
            is ListItem.SmsItem -> {
                val smsHolder = holder as SmsViewHolder
                val sms = item.sms
                smsHolder.textSender.text = sms.sender
                smsHolder.textBody.text = sms.body
                val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
                smsHolder.textDate.text = dateFormat.format(Date(sms.date))
            }
        }
    }

    override fun getItemCount() = visibleList.size

    class SmsViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textSender: TextView = view.findViewById(R.id.textSender)
        val textBody: TextView = view.findViewById(R.id.textBody)
        val textDate: TextView = view.findViewById(R.id.textDate)
    }

    class DateHeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textHeaderDate: TextView = view.findViewById(R.id.textHeaderDate)
        val textHeaderAmount: TextView = view.findViewById(R.id.textHeaderAmount)
        val imageExpand: ImageView = view.findViewById(R.id.imageExpand)
    }
    
    class SenderHeaderViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val textSenderHeader: TextView = view.findViewById(R.id.textSenderHeader)
        val textSenderAmount: TextView = view.findViewById(R.id.textSenderAmount)
        val imageExpand: ImageView = view.findViewById(R.id.imageExpandSender)
    }
}
