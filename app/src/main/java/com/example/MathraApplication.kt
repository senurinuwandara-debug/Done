package com.example

import android.app.Application
import com.example.data.MathraDatabase
import com.example.data.MathraEffectRepository
import com.example.data.MathraKeyboardStore

class MathraApplication : Application() {
    private val database: MathraDatabase by lazy {
        MathraDatabase.getInstance(this)
    }

    val effectRepository: MathraEffectRepository by lazy {
        MathraEffectRepository(this, dao = database.mathraDao())
    }

    val keyboardStore: MathraKeyboardStore by lazy {
        MathraKeyboardStore(this, dao = database.mathraDao())
    }
}
