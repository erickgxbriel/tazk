package com.aionfy.app

import android.app.Application

class AionfyApplication : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
