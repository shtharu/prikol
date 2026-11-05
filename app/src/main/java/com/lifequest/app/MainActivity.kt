package com.lifequest.app
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.lifequest.app.ui.HomeScreen
import com.lifequest.app.ui.LifeQuestTheme
import com.lifequest.app.viewmodel.QuestViewModel
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val repository = (application as LifeQuestApplication).repository
        setContent {
            LifeQuestTheme {
                val vm: QuestViewModel = viewModel(factory = QuestViewModel.Factory(repository))
                HomeScreen(viewModel = vm)
            }
        }
    }
}
