package com.goflowstudio.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.goflowstudio.core.model.AppearanceSettings
import com.goflowstudio.core.model.GlassBlurMode
import com.goflowstudio.core.model.MotionPreference
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppearanceRepositoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun TestScope.store() = PreferenceDataStoreFactory.create(scope = backgroundScope) {
        File(folder.root, "appearance.preferences_pb")
    }

    @Test
    fun defaultsWhenNothingIsSaved() = runTest {
        assertEquals(AppearanceSettings(), AppearanceRepository(store()).settings.first())
    }

    @Test
    fun choicesAreSaved() = runTest {
        val repository = AppearanceRepository(store())
        repository.setBlurMode(GlassBlurMode.Off)
        repository.setMotion(MotionPreference.Reduced)

        assertEquals(AppearanceSettings(GlassBlurMode.Off, MotionPreference.Reduced), repository.settings.first())
    }

    @Test
    fun unknownStoredValuesFallBackToDefaults() = runTest {
        val store = store()
        store.edit {
            it[stringPreferencesKey("glass_blur_mode")] = "Sparkly"
            it[stringPreferencesKey("motion_preference")] = ""
        }
        assertEquals(AppearanceSettings(), AppearanceRepository(store).settings.first())
    }
}
