package com.lifequest.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.lifequest.app.ui.FinanceScreen
import com.lifequest.app.ui.FinanceTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val financeDao = (application as LifeQuestApplication).database.financeDao()
        setContent {
            FinanceTheme {
                FinanceScreen(dao = financeDao)
            }
        }
    }
}
