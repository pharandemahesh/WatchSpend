package com.example.watchspend

import android.content.Context
import android.content.SharedPreferences

object FilterSettings {
    const val DEFAULT_FILTER_REGEX = "(?i)debited|spent|paid"
    const val DEFAULT_AMOUNT_REGEX = "(?i)(?:Rs\\.?|INR|Amount|Amt)\\s*([\\d,]+(?:\\.\\d+)?)"

    private const val PREFS_NAME = "WatchSpendSettings"
    private const val KEY_FILTER_REGEX = "filter_regex"
    private const val KEY_AMOUNT_REGEX = "amount_regex"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun getFilterRegex(context: Context): String {
        return getPrefs(context).getString(KEY_FILTER_REGEX, DEFAULT_FILTER_REGEX) ?: DEFAULT_FILTER_REGEX
    }

    fun setFilterRegex(context: Context, regex: String) {
        getPrefs(context).edit().putString(KEY_FILTER_REGEX, regex).apply()
    }

    fun getAmountRegex(context: Context): String {
        return getPrefs(context).getString(KEY_AMOUNT_REGEX, DEFAULT_AMOUNT_REGEX) ?: DEFAULT_AMOUNT_REGEX
    }

    fun setAmountRegex(context: Context, regex: String) {
        getPrefs(context).edit().putString(KEY_AMOUNT_REGEX, regex).apply()
    }
}
