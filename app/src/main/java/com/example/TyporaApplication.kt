package com.example

import android.app.Application

class TyporaApplication : Application() {
    lateinit var container: TyporaContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = TyporaContainer(this)
    }
}
