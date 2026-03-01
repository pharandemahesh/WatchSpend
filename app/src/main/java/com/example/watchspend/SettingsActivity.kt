package com.example.watchspend

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Telephony
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import java.util.Calendar

class SettingsActivity : AppCompatActivity() {

    private lateinit var adapter: SmsAdapter
    private var testDateGroups = ArrayList<DateGroup>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        val editFilterRegex = findViewById<EditText>(R.id.editFilterRegex)
        val editAmountRegex = findViewById<EditText>(R.id.editAmountRegex)
        val btnSaveSettings = findViewById<Button>(R.id.btnSaveSettings)
        val btnTestSettings = findViewById<Button>(R.id.btnTestSettings)
        val recyclerView = findViewById<RecyclerView>(R.id.recyclerViewTest)

        // Load existing settings
        editFilterRegex.setText(FilterSettings.getFilterRegex(this))
        editAmountRegex.setText(FilterSettings.getAmountRegex(this))

        // Setup RecyclerView for testing
        adapter = SmsAdapter(testDateGroups)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = adapter

        btnTestSettings.setOnClickListener {
            val fRegex = editFilterRegex.text.toString().trim()
            val aRegex = editAmountRegex.text.toString().trim()
            
            if (validate(fRegex, aRegex)) {
                testSettings(fRegex, aRegex)
            }
        }

        btnSaveSettings.setOnClickListener {
            val fRegex = editFilterRegex.text.toString().trim()
            val aRegex = editAmountRegex.text.toString().trim()

            if (validate(fRegex, aRegex)) {
                // Save new settings
                FilterSettings.setFilterRegex(this, fRegex)
                FilterSettings.setAmountRegex(this, aRegex)

                Toast.makeText(this, "Settings applied", Toast.LENGTH_SHORT).show()
                finish()
            }
        }
    }

    private fun validate(fRegex: String, aRegex: String): Boolean {
        if (fRegex.isEmpty()) {
            Toast.makeText(this, "Filter regex cannot be empty", Toast.LENGTH_SHORT).show()
            return false
        }
        if (aRegex.isEmpty()) {
            Toast.makeText(this, "Amount extraction regex cannot be empty", Toast.LENGTH_SHORT).show()
            return false
        }
        try {
            Regex(fRegex)
        } catch (e: Exception) {
            Toast.makeText(this, "Invalid Filter Regex: ${e.message}", Toast.LENGTH_LONG).show()
            return false
        }
        try {
            Regex(aRegex)
        } catch (e: Exception) {
            Toast.makeText(this, "Invalid Amount Regex: ${e.message}", Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }

    private fun testSettings(fRegexStr: String, aRegexStr: String) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS) != PackageManager.PERMISSION_GRANTED) {
            Toast.makeText(this, "Permission required to test settings", Toast.LENGTH_SHORT).show()
            return
        }

        val smsList = ArrayList<Sms>()
        // Look back 30 days for testing
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.DAY_OF_YEAR, -30)
        val minDate = calendar.timeInMillis

        try {
            val filterRegex = Regex(fRegexStr)
            val cursor = contentResolver.query(
                Telephony.Sms.CONTENT_URI,
                null,
                "${Telephony.Sms.DATE} >= ?",
                arrayOf(minDate.toString()),
                "${Telephony.Sms.DATE} DESC"
            )

            if (cursor != null && cursor.moveToFirst()) {
                val bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY)
                val addressIndex = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val dateIndex = cursor.getColumnIndex(Telephony.Sms.DATE)

                do {
                    val body = cursor.getString(bodyIndex)
                    if (body != null && filterRegex.containsMatchIn(body)) {
                        val address = cursor.getString(addressIndex)
                        val date = cursor.getLong(dateIndex)
                        smsList.add(Sms(address ?: "Unknown", body, date))
                    }
                } while (cursor.moveToNext())
                cursor.close()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
        }

        if (smsList.isEmpty()) {
            Toast.makeText(this, "No messages matched the filter regex", Toast.LENGTH_SHORT).show()
        }

        // Process data for the adapter
        val amountRegex = Regex(aRegexStr)
        val groupedByDate = smsList.groupBy { getRelativeDate(it.date) }
        val dateGroups = ArrayList<DateGroup>()

        groupedByDate.forEach { (dateLabel, dateSmsList) ->
            val groupedBySender = dateSmsList.groupBy { it.sender }
            val senderGroups = ArrayList<SenderGroup>()
            var dateTotal = 0.0

            groupedBySender.forEach { (senderName, senderSmsList) ->
                var senderTotal = 0.0
                senderSmsList.forEach { sms ->
                    val match = amountRegex.find(sms.body)
                    if (match != null && match.groupValues.size > 1) {
                        val amountStr = match.groupValues[1].replace(",", "")
                        senderTotal += amountStr.toDoubleOrNull() ?: 0.0
                    }
                }
                dateTotal += senderTotal
                senderGroups.add(SenderGroup(senderName, senderTotal, senderSmsList, true))
            }
            dateGroups.add(DateGroup(dateLabel, dateTotal, senderGroups, true))
        }

        adapter.updateData(dateGroups)
    }

    private fun getRelativeDate(dateTimestamp: Long): String {
        val smsTime = Calendar.getInstance()
        smsTime.timeInMillis = dateTimestamp
        val nowTime = Calendar.getInstance()
        smsTime.set(Calendar.HOUR_OF_DAY, 0); smsTime.set(Calendar.MINUTE, 0); smsTime.set(Calendar.SECOND, 0); smsTime.set(Calendar.MILLISECOND, 0)
        nowTime.set(Calendar.HOUR_OF_DAY, 0); nowTime.set(Calendar.MINUTE, 0); nowTime.set(Calendar.SECOND, 0); nowTime.set(Calendar.MILLISECOND, 0)
        val diff = nowTime.timeInMillis - smsTime.timeInMillis
        val days = diff / (24 * 60 * 60 * 1000)
        return when (days) {
            0L -> "Today"
            1L -> "Yesterday"
            else -> java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(dateTimestamp))
        }
    }
}
