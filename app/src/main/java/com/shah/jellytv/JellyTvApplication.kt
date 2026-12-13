package com.shah.jellytv

import android.app.Application
import com.shah.jellytv.di.appModule
import org.koin.android.ext.koin.androidContext
import org.koin.core.context.startKoin

class JellyTvApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            androidContext(this@JellyTvApplication)
            modules(appModule)
        }
    }
}
