package com.lifequest.app
import android.app.Application
import com.lifequest.app.data.LifeQuestDatabase
import com.lifequest.app.data.QuestRepository
class LifeQuestApplication : Application() {
    val database by lazy { LifeQuestDatabase.getInstance(this) }
    val repository by lazy { QuestRepository(database) }
}
