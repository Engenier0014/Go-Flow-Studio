package com.goflowstudio.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.goflowstudio.core.model.AppearanceSettings
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.MotionPreference
import java.io.IOException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map

private val Context.appearanceDataStore: DataStore<Preferences> by preferencesDataStore(name = "appearance")

/** Persists the user's appearance choices (glass blur and motion). */
class AppearanceRepository(private val dataStore: DataStore<Preferences>) {

    constructor(context: Context) : this(context.applicationContext.appearanceDataStore)

    val settings: Flow<AppearanceSettings> = dataStore.data
        .catch { error -> if (error is IOException) emit(emptyPreferences()) else throw error }
        .map { prefs ->
            AppearanceSettings(
                blurMode = prefs[BLUR_MODE].toEnum(GlassBlurMode.Auto),
                motion = prefs[MOTION].toEnum(MotionPreference.System),
            )
        }

    suspend fun setBlurMode(mode: GlassBlurMode) {
        dataStore.edit { it[BLUR_MODE] = mode.name }
    }

    suspend fun setMotion(preference: MotionPreference) {
        dataStore.edit { it[MOTION] = preference.name }
    }

    private companion object {
        val BLUR_MODE = stringPreferencesKey("glass_blur_mode")
        val MOTION = stringPreferencesKey("motion_preference")
    }
}

private inline fun <reified E : Enum<E>> String?.toEnum(default: E): E =
    this?.let { name -> enumValues<E>().firstOrNull { it.name == name } } ?: default
