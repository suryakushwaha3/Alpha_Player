package com.example.alphaplayer.utils

import android.util.Log
import com.example.alphaplayer.BuildConfig

object Logger {
    private const val TAG = "AlphaPlayerSecurity"

    fun d(message: String) {
        if (BuildConfig.DEBUG) {
            Log.d(TAG, message)
        }
    }

    fun e(message: String, throwable: Throwable? = null) {
        if (BuildConfig.DEBUG) {
            Log.e(TAG, message, throwable)
        } else {
            Log.e(TAG, "An operational error occurred.")
        }
    }
}