package com.example.chatapp.utils

import android.content.Context
import android.content.SharedPreferences

class SharedPrefsHelper(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(Constants.PREF_NAME,
        Context.MODE_PRIVATE)

    // luu user id
    fun saveUserId(userId: String){
        prefs.edit().putString(Constants.KEY_USER_ID, userId);
    }

    // lay user id
    fun getUserId(): String ? {
        return prefs.getString(Constants.KEY_USER_ID, null)
    }

    // luu trang thai dang nhạp
    fun setLoggedIn(isLoggedIn: Boolean){
        prefs.edit().putBoolean(Constants.KEY_IS_LOGGED_IN, isLoggedIn).apply()
    }


    fun isLoggedIn(): Boolean {
        return prefs.getBoolean(Constants.KEY_IS_LOGGED_IN, false)
    }

    fun clearData(){
        prefs.edit().clear().apply()
    }
}