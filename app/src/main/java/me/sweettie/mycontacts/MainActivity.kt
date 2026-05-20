package me.sweettie.mycontacts

import android.Manifest
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.os.RemoteException
import android.provider.ContactsContract
import android.text.Editable
import android.text.TextWatcher
import android.view.Menu
import android.view.MenuItem
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    var contactService: IContactService? = null

    private lateinit var adapter: ContactAdapter
    private lateinit var contacts: List<ContactAdapter.Contact>

    private lateinit var contactList: RecyclerView
    private lateinit var contactSearch: EditText

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            contactService = IContactService.Stub.asInterface(service)
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            contactService = null
        }
    }


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val intent = Intent().apply {
            component =
                ComponentName("me.sweettie.mycontacts", "me.sweettie.mycontacts.ContactService")
        }
        bindService(intent, serviceConnection, BIND_AUTO_CREATE)

        contactList = findViewById(R.id.contact_list)
        contactSearch = findViewById(R.id.search_contact)

        if (checkAndRequestWriteContactsPermission())
            loadLogic()


    }

    private var pendingPhoneNumber = ""
    private fun makePhoneCall(phone: String) {
        if (checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            val intent = Intent(Intent.ACTION_CALL)
            intent.data = Uri.parse("tel:$phone")
            startActivity(intent)
        } else {
            requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), 1002)
            pendingPhoneNumber = phone
        }
    }

    private fun loadLogic() {
        contacts = loadContacts()
        println(contacts.size)
        println("CONTACTS SIZE!")
        adapter = ContactAdapter(contacts) { name: String, phone: String ->
            AlertDialog.Builder(this)
                .setTitle("Позвонить \"$name\"")
                .setMessage("Вы хотите позвонить на номер $phone?")
                .setPositiveButton("Да") { _, _ ->
                    makePhoneCall(phone)
                }
                .setNegativeButton("Нет", null)
                .show()
        }
        contactList.layoutManager = LinearLayoutManager(this)
        contactList.adapter = adapter

        contactSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}

            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                adapter.filter(s.toString())
            }

            override fun afterTextChanged(s: Editable?) {}

        })
    }

    @SuppressLint("Recycle")
    private fun loadContacts(): ArrayList<ContactAdapter.Contact> {
        val l = ArrayList<ContactAdapter.Contact>()
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            ),
            null, null,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME + " ASC"
        )
        cursor?.use {
            val idIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val nameIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)

            while (it.moveToNext()) {
                val id = it.getString(idIndex)
                val name = it.getString(nameIndex)
                val number = it.getString(numberIndex)
                l.add(ContactAdapter.Contact(id, name ?: "", number ?: ""))
            }
        }
        return l
    }

    override fun onDestroy() {
        super.onDestroy()
        unbindService(serviceConnection)
    }


    private fun checkAndRequestWriteContactsPermission(): Boolean {
        return if (checkSelfPermission(Manifest.permission.WRITE_CONTACTS) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(
                    Manifest.permission.WRITE_CONTACTS,
                    Manifest.permission.READ_CONTACTS,
                    Manifest.permission.CALL_PHONE
                ), 1001
            )
            false
        } else {
            true
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 1001) {
            var allGood = true
            grantResults.forEach {
                if (it != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(this, "Не выданы все разрешения!", Toast.LENGTH_LONG).show()
                    allGood = false
                    return@forEach
                }
            }
            if (allGood)
                loadLogic()
        } else if (requestCode == 1002) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                makePhoneCall(pendingPhoneNumber)
            } else {
                Toast.makeText(this, "Разрешение на звонок не предоставлено", Toast.LENGTH_SHORT)
                    .show()
            }
            pendingPhoneNumber = ""
        }
    }


    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.menu, menu)
        return true
    }

    @SuppressLint("NotifyDataSetChanged")
    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_remove_duplicates -> {
                contactService?.let {
                    try {
                        val count = it.removeDuplicateContacts()
                        Toast.makeText(this, "Дубликаты удалены ($count шт.)", Toast.LENGTH_LONG)
                            .show()
                        adapter.updateData(loadContacts())
                    } catch (e: RemoteException) {
                        e.printStackTrace()
                        Toast.makeText(this, "Ошибка при удалении", Toast.LENGTH_LONG).show()
                    }
                } ?: run {
                    Toast.makeText(this, "Сервис не подключен", Toast.LENGTH_SHORT).show()
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}