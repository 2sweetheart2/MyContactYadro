package me.sweettie.mycontacts

import android.app.Service
import android.content.ContentUris
import android.content.Intent
import android.net.Uri
import android.os.IBinder
import android.provider.ContactsContract


class ContactService : Service() {

    private val binder = object : IContactService.Stub() {
        override fun removeDuplicateContacts(): Int {
            return removeDubplicateContacts()
        }
    }


    override fun onBind(intent: Intent?): IBinder {
        return binder
    }

    private fun removeDubplicateContacts(): Int {
        val cursor = contentResolver.query(
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
            arrayOf(
                ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
                ContactsContract.CommonDataKinds.Phone.NUMBER,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME
            ),
            null,
            null,
            null
        )
        cursor.use {
            val nums = HashMap<String, String>()
            val duplicateContactIds = HashSet<Long>()

            val idIndex = it!!.getColumnIndex(ContactsContract.CommonDataKinds.Phone.CONTACT_ID)
            val contactName = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numberIndex = it.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            while (it.moveToNext()) {
                val name = it.getString(contactName)
                val num = normalizePhoneNumber(it.getString(numberIndex))
                val id = it.getLong(idIndex)

                if (!nums.containsKey(num))
                    nums[num] = name
                else {
                    if (nums[num].equals(name))
                        duplicateContactIds.add(id)
                }
            }
            val size = duplicateContactIds.size
            duplicateContactIds.forEach {
                val contactUri: Uri =
                    ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, it)
                contentResolver.delete(contactUri, null, null)
            }

            return size
        }
    }

    private fun normalizePhoneNumber(number: String?): String {
        return number?.replace(Regex("[\\s\\-()]"), "") ?: ""
    }
}