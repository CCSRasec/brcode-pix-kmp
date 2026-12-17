package dev.ccsrasec.brcode.android

import android.app.Application
import dev.ccsrasec.brcode.di.initKoin
import org.koin.android.ext.koin.androidContext

class BrCodeApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin { androidContext(this@BrCodeApplication) }
    }
}
