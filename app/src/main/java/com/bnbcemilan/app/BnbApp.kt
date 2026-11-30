package com.bnbcemilan.app

import android.app.Application

/** Application: memegang [AppContainer] (DI manual). */
class BnbApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
