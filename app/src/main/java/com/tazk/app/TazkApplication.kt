package com.tazk.app

import android.app.Application

class TazkApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
