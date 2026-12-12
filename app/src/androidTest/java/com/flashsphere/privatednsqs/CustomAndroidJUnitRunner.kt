package com.flashsphere.privatednsqs

import android.os.Bundle
import androidx.test.runner.AndroidJUnitRunner

class CustomAndroidJUnitRunner : AndroidJUnitRunner() {
    override fun onCreate(arguments: Bundle?) {
        System.setProperty("kotlinx.coroutines.test.default_timeout", "10s")
        super.onCreate(arguments)
    }
}
