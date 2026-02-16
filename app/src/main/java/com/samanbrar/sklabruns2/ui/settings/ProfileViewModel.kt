package com.samanbrar.sklabruns2.ui.settings

import android.graphics.Bitmap
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel

class ProfileViewModel: ViewModel() {
    val profileImg = MutableLiveData<Bitmap>()
    val userName = MutableLiveData<String>()
    val userEmail = MutableLiveData<String>()
    val userPhone = MutableLiveData<String>()
    val userGender = MutableLiveData<Boolean>()
    val userClassYear = MutableLiveData<Int>()
    val userMajor = MutableLiveData<String>()
}