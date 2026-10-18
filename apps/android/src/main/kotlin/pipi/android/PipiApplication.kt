package pipi.android

import android.app.Application
import pipi.android.discovery.AppContainer
import pipi.android.service.PipiCommunicationService

class PipiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        PipiCommunicationService.start(this)
    }
}
