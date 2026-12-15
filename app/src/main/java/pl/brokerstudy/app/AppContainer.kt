package pl.brokerstudy.app

import android.app.Application
import pl.brokerstudy.app.data.ProgressDatabase
import pl.brokerstudy.app.data.QuestionDatabase
import pl.brokerstudy.app.data.Repository

class BrokerApp : Application() {
    val repository: Repository by lazy {
        Repository(QuestionDatabase.create(this).dao(), ProgressDatabase.create(this).dao())
    }
}
