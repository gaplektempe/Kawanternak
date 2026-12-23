package id.kawanternak.app

import android.app.Application
import id.kawanternak.app.ads.AdsGatewayProvider
import id.kawanternak.app.ads.ConnectivityMonitor
import id.kawanternak.app.data.db.KawanTernakDatabase
import id.kawanternak.app.data.prefs.AppPreferences
import id.kawanternak.app.data.repository.FarmRepository

class KawanTernakApp : Application() {
    lateinit var database: KawanTernakDatabase
        private set
    lateinit var preferences: AppPreferences
        private set
    lateinit var repository: FarmRepository
        private set

    override fun onCreate() {
        super.onCreate()
        ConnectivityMonitor.start(this)
        AdsGatewayProvider.instance.initialize(this)
        database = KawanTernakDatabase.getInstance(this)
        preferences = AppPreferences(this)
        repository = FarmRepository(this, database, preferences)
    }
}
