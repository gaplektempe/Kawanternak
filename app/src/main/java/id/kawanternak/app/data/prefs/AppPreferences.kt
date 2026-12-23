package id.kawanternak.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "kawan_ternak_prefs")

data class UserSettings(
    val onboardingDone: Boolean = false,
    val language: String = "id", // id | en
    val currency: String = "IDR", // IDR | USD | OTHER
    val weightUnit: String = "kg", // kg | lb
    val farmName: String = "",
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val coiWarnThreshold: Double = 0.125
)

class AppPreferences(private val context: Context) {
    private object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val LANGUAGE = stringPreferencesKey("language")
        val CURRENCY = stringPreferencesKey("currency")
        val WEIGHT_UNIT = stringPreferencesKey("weight_unit")
        val FARM_NAME = stringPreferencesKey("farm_name")
        val GEMINI_API_KEY = stringPreferencesKey("gemini_api_key")
        val GEMINI_MODEL = stringPreferencesKey("gemini_model")
        val COI_THRESHOLD = doublePreferencesKey("coi_warn_threshold")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { p ->
        UserSettings(
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            language = p[Keys.LANGUAGE] ?: "id",
            currency = p[Keys.CURRENCY] ?: "IDR",
            weightUnit = p[Keys.WEIGHT_UNIT] ?: "kg",
            farmName = p[Keys.FARM_NAME] ?: "",
            geminiApiKey = p[Keys.GEMINI_API_KEY] ?: "",
            geminiModel = p[Keys.GEMINI_MODEL] ?: "gemini-2.5-flash",
            coiWarnThreshold = p[Keys.COI_THRESHOLD] ?: 0.125
        )
    }

    suspend fun getSettings(): UserSettings = settingsFlow.first()

    suspend fun saveOnboardingBasics(
        language: String,
        currency: String,
        weightUnit: String,
        farmName: String
    ) {
        context.dataStore.edit { p ->
            p[Keys.LANGUAGE] = language
            p[Keys.CURRENCY] = currency
            p[Keys.WEIGHT_UNIT] = weightUnit
            p[Keys.FARM_NAME] = farmName.trim()
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun updateLanguage(language: String) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun updateCurrencyAndUnit(currency: String, weightUnit: String) {
        context.dataStore.edit {
            it[Keys.CURRENCY] = currency
            it[Keys.WEIGHT_UNIT] = weightUnit
        }
    }

    suspend fun updateFarmName(name: String) {
        context.dataStore.edit { it[Keys.FARM_NAME] = name.trim() }
    }

    suspend fun updateGeminiConfig(apiKey: String, model: String) {
        context.dataStore.edit {
            it[Keys.GEMINI_API_KEY] = apiKey.trim()
            it[Keys.GEMINI_MODEL] = model.trim().ifBlank { "gemini-2.5-flash" }
        }
    }

    suspend fun updateCoiThreshold(threshold: Double) {
        context.dataStore.edit { it[Keys.COI_THRESHOLD] = threshold.coerceIn(0.01, 0.5) }
    }
}
