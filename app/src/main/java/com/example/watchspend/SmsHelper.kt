package com.example.watchspend

import android.content.Context
import android.provider.Telephony
import java.util.Calendar

object SmsHelper {

    fun getTodaySpent(context: Context): Double {
        var totalAmount = 0.0
        
        // Check permission strictly inside helper or assume caller checked?
        // Query will fail or return empty if no permission, usually throws SecurityException.
        try {
             val calendar = Calendar.getInstance()
             calendar.set(Calendar.HOUR_OF_DAY, 0)
             calendar.set(Calendar.MINUTE, 0)
             calendar.set(Calendar.SECOND, 0)
             calendar.set(Calendar.MILLISECOND, 0)
             val minDate = calendar.timeInMillis

             val contentResolver = context.contentResolver
             val filterRegex = Regex(FilterSettings.getFilterRegex(context))
             val cursor = contentResolver.query(
                 Telephony.Sms.CONTENT_URI,
                 null, 
                 "${Telephony.Sms.DATE} >= ?",
                 arrayOf(minDate.toString()),
                 "${Telephony.Sms.DATE} DESC"
             )

             if (cursor != null && cursor.moveToFirst()) {
                 val bodyIndex = cursor.getColumnIndex(Telephony.Sms.BODY)
                 do {
                     if (bodyIndex != -1) {
                         val body = cursor.getString(bodyIndex)
                         if (body != null && filterRegex.containsMatchIn(body)) {
                             totalAmount += extractAmount(body, context)
                         }
                     }
                 } while (cursor.moveToNext())
                 cursor.close()
             }
        } catch (e: Exception) {
            e.printStackTrace()
            return 0.0
        }
        
        return totalAmount
    }

    private fun extractAmount(body: String, context: Context): Double {
        try {
            val regexStr = FilterSettings.getAmountRegex(context)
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
}
