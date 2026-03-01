package com.example.watchspend

import android.Manifest
import android.content.pm.PackageManager
import android.content.Intent
import android.os.Bundle
import android.provider.Telephony
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.Toolbar
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

class MainActivity : AppCompatActivity() {

    private val READ_SMS_PERMISSION_CODE = 101

    private var allLoadedSms: List<Sms> = ArrayList()
    private val availableSenders = ArrayList<String>()
    private val selectedSenders = HashSet<String>()
    private var isAllSelected = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val toolbar = findViewById<Toolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        // Ensure title is set if not using manifest label
        supportActionBar?.title = getString(R.string.app_name)

        setupSpinner()
        setupSenderSelector()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.main_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.action_settings -> {
                startActivity(Intent(this, SettingsActivity::class.java))
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }

    override fun onResume() {
        super.onResume()
        if (checkPermission()) {
            refreshData()
        }
    }

    private fun refreshData() {
        val spinner = findViewById<android.widget.Spinner>(R.id.spinnerFilter)
        val position = spinner.selectedItemPosition
        val days = when(position) {
            0 -> 0 // Today
            1 -> 7
            2 -> 10
            3 -> 30
            else -> 30
        }
        loadSms(days)
    }

    private fun setupSpinner() {
        val spinner = findViewById<android.widget.Spinner>(R.id.spinnerFilter)
        val durations = arrayOf("Today", "1 Week", "10 Days", "1 Month")
        val adapter = android.widget.ArrayAdapter(this, android.R.layout.simple_spinner_item, durations)
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item)
        spinner.adapter = adapter
        spinner.setSelection(1) // Default to "1 Week"
        
        spinner.onItemSelectedListener = object : android.widget.AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: android.widget.AdapterView<*>, view: android.view.View?, position: Int, id: Long) {
                val days = when(position) {
                    0 -> 0
                    1 -> 7
                    2 -> 10
                    3 -> 30
                    else -> 30
                }
                
                if (checkPermission()) {
                    loadSms(days)
                } else {
                    requestPermission()
                }
            }
            override fun onNothingSelected(parent: android.widget.AdapterView<*>) {}
        }
    }

    private fun setupSenderSelector() {
        val tvSelector = findViewById<android.widget.TextView>(R.id.tvSenderSelector)
        tvSelector.setOnClickListener {
            showSenderSelectionDialog()
        }
    }
    
    private fun showSenderSelectionDialog() {
        if (availableSenders.isEmpty()) {
            Toast.makeText(this, "No senders found", Toast.LENGTH_SHORT).show()
            return
        }

        val view = android.view.LayoutInflater.from(this).inflate(R.layout.dialog_sender_selection, null)
        val listView = view.findViewById<android.widget.ListView>(R.id.listViewSenders)
        val btnSelectAll = view.findViewById<android.widget.Button>(R.id.btnSelectAll)
        val btnDeselectAll = view.findViewById<android.widget.Button>(R.id.btnDeselectAll)

        val adapter = android.widget.ArrayAdapter(
            this,
            android.R.layout.simple_list_item_multiple_choice,
            availableSenders
        )
        listView.adapter = adapter
        listView.choiceMode = android.widget.ListView.CHOICE_MODE_MULTIPLE

        for (i in availableSenders.indices) {
            if (selectedSenders.contains(availableSenders[i])) {
                listView.setItemChecked(i, true)
            }
        }

        btnSelectAll.setOnClickListener {
            for (i in 0 until adapter.count) {
                listView.setItemChecked(i, true)
            }
        }

        btnDeselectAll.setOnClickListener {
            for (i in 0 until adapter.count) {
                listView.setItemChecked(i, false)
            }
        }

        val builder = androidx.appcompat.app.AlertDialog.Builder(this)
        builder.setTitle("Select Senders")
        builder.setView(view)
        
        builder.setPositiveButton("OK") { _, _ ->
            selectedSenders.clear()
            val checkedPositions = listView.checkedItemPositions
            for (i in 0 until adapter.count) {
                if (checkedPositions.get(i)) {
                    selectedSenders.add(availableSenders[i])
                }
            }
            
            isAllSelected = selectedSenders.size == availableSenders.size
            updateSenderSelectorText()
            displayData()
        }
        
        builder.setNegativeButton("Cancel", null)
        builder.show()
    }
    
    private fun updateSenderSelectorText() {
        val tvSelector = findViewById<android.widget.TextView>(R.id.tvSenderSelector)
        if (selectedSenders.isEmpty()) {
            tvSelector.text = "None Selected"
        } else if (selectedSenders.size == availableSenders.size) {
            tvSelector.text = "All Senders (${availableSenders.size})"
        } else {
            tvSelector.text = "${selectedSenders.size} Selected"
        }
    }

    private fun checkPermission(): Boolean {
        val result = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_SMS)
        return result == PackageManager.PERMISSION_GRANTED
    }

    private fun requestPermission() {
        ActivityCompat.requestPermissions(
            this,
            arrayOf(Manifest.permission.READ_SMS),
            READ_SMS_PERMISSION_CODE
        )
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == READ_SMS_PERMISSION_CODE) {
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                refreshData()
            } else {
                Toast.makeText(this, "Permission denied to read SMS", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun loadSms(daysLookBack: Int) {
        val smsList = ArrayList<Sms>()
        val calendar = java.util.Calendar.getInstance()
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0)
        calendar.set(java.util.Calendar.MINUTE, 0)
        calendar.set(java.util.Calendar.SECOND, 0)
        calendar.set(java.util.Calendar.MILLISECOND, 0)
        
        if (daysLookBack > 0) {
            calendar.add(java.util.Calendar.DAY_OF_YEAR, -daysLookBack)
        }
        val minDate = calendar.timeInMillis
        
        try {
            val filterRegexStr = FilterSettings.getFilterRegex(this)
            val filterRegex = try { Regex(filterRegexStr) } catch (e: Exception) { Regex(".*") }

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
                    if (bodyIndex != -1 && addressIndex != -1 && dateIndex != -1) {
                        val body = cursor.getString(bodyIndex)
                        if (body != null && filterRegex.containsMatchIn(body)) {
                            val address = cursor.getString(addressIndex)
                            val date = cursor.getLong(dateIndex)
                            smsList.add(Sms(address ?: "Unknown", body, date))
                        }
                    }
                } while (cursor.moveToNext())
                cursor.close()
            }
        } catch (e: Exception) {
            Toast.makeText(this, "Error reading SMS: ${e.message}", Toast.LENGTH_LONG).show()
            e.printStackTrace()
        }

        allLoadedSms = smsList
        updateSenderList()
        displayData()
    }
    
    private fun updateSenderList() {
        val newSenders = allLoadedSms.map { it.sender }.distinct().sorted()
        val validPrevSelection = selectedSenders.filter { newSenders.contains(it) }
        
        availableSenders.clear()
        availableSenders.addAll(newSenders)
        
        selectedSenders.clear()
        if (isAllSelected || validPrevSelection.isEmpty()) {
            selectedSenders.addAll(availableSenders)
            isAllSelected = true
        } else {
            selectedSenders.addAll(validPrevSelection)
            isAllSelected = selectedSenders.size == availableSenders.size
        }
        
        updateSenderSelectorText()
    }

    private fun displayData() {
        val filteredList = allLoadedSms.filter { selectedSenders.contains(it.sender) }

        val groupedByDate = filteredList.groupBy { getRelativeDate(it.date) }
        val dateGroups = ArrayList<DateGroup>()
        
        groupedByDate.forEach { (dateLabel, dateSmsList) ->
            val groupedBySender = dateSmsList.groupBy { it.sender }
            val senderGroups = ArrayList<SenderGroup>()
            var dateTotal = 0.0

            groupedBySender.forEach { (senderName, senderSmsList) ->
                var senderTotal = 0.0
                senderSmsList.forEach { sms ->
                    senderTotal += extractAmount(sms.body)
                }
                dateTotal += senderTotal
                senderGroups.add(SenderGroup(senderName, senderTotal, senderSmsList, false))
            }
            dateGroups.add(DateGroup(dateLabel, dateTotal, senderGroups, false))
        }

        val recyclerView = findViewById<RecyclerView>(R.id.recyclerView)
        recyclerView.layoutManager = LinearLayoutManager(this)
        recyclerView.adapter = SmsAdapter(dateGroups)
    }
    
    private fun extractAmount(body: String): Double {
        try {
            val regexStr = FilterSettings.getAmountRegex(this)
            val regex = Regex(regexStr)
            val match = regex.find(body)
            if (match != null) {
                val amountStr = match.groupValues[1].replace(",", "")
                return amountStr.toDoubleOrNull() ?: 0.0
            }
        } catch (e: Exception) {
            return 0.0
        }
        return 0.0
    }

    private fun getRelativeDate(dateTimestamp: Long): String {
        val smsTime = java.util.Calendar.getInstance()
        smsTime.timeInMillis = dateTimestamp
        val nowTime = java.util.Calendar.getInstance()
        smsTime.set(java.util.Calendar.HOUR_OF_DAY, 0); smsTime.set(java.util.Calendar.MINUTE, 0); smsTime.set(java.util.Calendar.SECOND, 0); smsTime.set(java.util.Calendar.MILLISECOND, 0)
        nowTime.set(java.util.Calendar.HOUR_OF_DAY, 0); nowTime.set(java.util.Calendar.MINUTE, 0); nowTime.set(java.util.Calendar.SECOND, 0); nowTime.set(java.util.Calendar.MILLISECOND, 0)
        val diff = nowTime.timeInMillis - smsTime.timeInMillis
        val days = diff / (24 * 60 * 60 * 1000)
        return when (days) {
            0L -> "Today"
            1L -> "Yesterday"
            else -> java.text.SimpleDateFormat("d MMM", java.util.Locale.getDefault()).format(java.util.Date(dateTimestamp))
        }
    }
}
