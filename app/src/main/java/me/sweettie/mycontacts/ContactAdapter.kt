package me.sweettie.mycontacts

import android.annotation.SuppressLint
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView

class ContactAdapter(private var contacts: List<Contact>, private val onPhoneClick: (String, String) -> Unit) :
    RecyclerView.Adapter<ContactAdapter.ViewHolder>() {

    private var filteredContacts: List<Contact> = contacts.toList()
    private var lastFiltersS = ""
    data class Contact(
        val id: String,
        val name: String,
        val phoneNumber: String,
    )

    @SuppressLint("NotifyDataSetChanged")
    fun updateData(newContacts: List<Contact>) {
        contacts = newContacts
        filteredContacts = newContacts.toList()
        filter(lastFiltersS)
        notifyDataSetChanged()
    }

    class ViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val ctName = view.findViewById<TextView>(R.id.contact_name)
        val ctPhone = view.findViewById<TextView>(R.id.contact_phone)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val view =
            LayoutInflater.from(parent.context).inflate(R.layout.contact_item, parent, false)
        return ViewHolder(view)
    }

    override fun getItemCount(): Int = filteredContacts.size



    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        val contact = filteredContacts[position]
        holder.ctName.text = contact.name
        holder.ctPhone.text = contact.phoneNumber

        holder.itemView.setOnClickListener {
            onPhoneClick(contact.name,contact.phoneNumber)
        }
    }

    @SuppressLint("NotifyDataSetChanged")
    fun filter(s: String) {
        val lowerS = s.lowercase()
        filteredContacts = if (s.isEmpty()) contacts else {
            contacts.filter {
                it.name.lowercase().contains(lowerS) || it.phoneNumber.contains(lowerS)
            }
        }
        notifyDataSetChanged()
        lastFiltersS = s
    }
}


