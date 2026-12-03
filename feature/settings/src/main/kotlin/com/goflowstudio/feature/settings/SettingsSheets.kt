package com.goflowstudio.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.goflowstudio.core.designsystem.component.GlassButton
import com.goflowstudio.core.designsystem.component.GlassButtonStyle
import com.goflowstudio.core.designsystem.component.GlassBottomSheet
import com.goflowstudio.core.designsystem.component.GlassCard
import com.goflowstudio.core.designsystem.component.GlassDivider
import com.goflowstudio.core.designsystem.component.GlassSettingsItem
import com.goflowstudio.core.designsystem.component.SheetBullet
import com.goflowstudio.core.designsystem.component.SheetParagraph
import com.goflowstudio.core.designsystem.icon.GoFlowIcons
import com.goflowstudio.core.designsystem.theme.GoFlowTheme

enum class SettingsSheet(val title: String) {
    AiProvider("AI Director"),
    ElevenLabs("ElevenLabs"),
    CloudRendering("Cloud Rendering"),
    GoogleAccount("Your Google account"),
    Publishing("Publishing"),
    ExtensionSafety("Extension safety"),
    Licences("Open-source licences"),
}

@Composable
internal fun SettingsSheetContent(sheet: SettingsSheet, onDismiss: () -> Unit) {
    GlassBottomSheet(onDismissRequest = onDismiss, title = sheet.title, modifier = Modifier.testTag("settings_sheet")) {
        when (sheet) {
            SettingsSheet.AiProvider -> {
                SheetParagraph("Setting up an AI provider arrives in Phase 5, together with the AI Director.")
                SheetBullet("You choose the provider and paste your own API key.", icon = GoFlowIcons.Wand)
                SheetBullet("Keys are encrypted with an Android Keystore key and never shown again after saving.", icon = GoFlowIcons.Lock)
                SheetBullet("Nothing is sent anywhere until you set it up.", icon = GoFlowIcons.Shield)
            }
            SettingsSheet.ElevenLabs -> {
                SheetParagraph("ElevenLabs voice-over arrives in Phase 7.")
                SheetBullet("It uses your own ElevenLabs account and API key, stored encrypted on this phone.", icon = GoFlowIcons.Lock)
                SheetBullet("Voices are only generated from scripts you approved.", icon = GoFlowIcons.CheckCircle)
            }
            SettingsSheet.CloudRendering -> {
                SheetParagraph("Cloud rendering is optional and arrives in Phase 8.")
                SheetBullet("Videos render on the phone by default.", icon = GoFlowIcons.Phone)
                SheetBullet("A render service is only used if you set one up and approve its cost.", icon = GoFlowIcons.Cloud)
            }
            SettingsSheet.GoogleAccount -> {
                SheetBullet("Go-Flow never asks for your Gmail password, one-time codes, cookies or tokens.", icon = GoFlowIcons.Shield)
                SheetBullet("You sign in to Google Flow inside the browser, the same way as on a computer.", icon = GoFlowIcons.Browser)
                SheetBullet("Generation uses your own Google account and its credits. Go-Flow never changes credits or limits.", icon = GoFlowIcons.User)
            }
            SettingsSheet.Publishing -> {
                SheetBullet("Go-Flow prepares a delivery package: the video, a thumbnail, a title and a description.", icon = GoFlowIcons.Package)
                SheetBullet("It never publishes anything. Uploading is always your own final step.", icon = GoFlowIcons.Lock)
            }
            SettingsSheet.ExtensionSafety -> {
                SheetBullet("Before an extension is enabled, Go-Flow shows its permissions and asks you.", icon = GoFlowIcons.Puzzle)
                SheetBullet("The original package is kept unchanged and checked by its fingerprint (SHA-256).", icon = GoFlowIcons.Shield)
                SheetBullet("Packages are inspected without running their code.", icon = GoFlowIcons.Search)
            }
            SettingsSheet.Licences -> LicencesContent()
        }
    }
}

private data class Licence(val name: String, val licence: String, val note: String)

private val Licences = listOf(
    Licence("Urbanist font", "SIL Open Font License 1.1", "Copyright 2021 The Urbanist Project Authors"),
    Licence("Haze", "Apache License 2.0", "Backdrop blur, by Chris Banes and contributors"),
    Licence("Jetpack Compose and AndroidX", "Apache License 2.0", "The Android Open Source Project"),
    Licence("Kotlin and kotlinx.coroutines", "Apache License 2.0", "JetBrains and contributors"),
)

@Composable
private fun LicencesContent() {
    val context = LocalContext.current
    var showFontLicence by rememberSaveable { mutableStateOf(false) }
    val fontLicence = remember {
        runCatching { context.assets.open("licenses/urbanist-OFL.txt").bufferedReader().use { it.readText() } }
            .getOrElse { "The licence text could not be read: ${it.message}" }
    }
    GlassCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 4.dp)) {
        Licences.forEachIndexed { index, licence ->
            if (index > 0) GlassDivider()
            GlassSettingsItem(title = licence.name, subtitle = "${licence.licence} · ${licence.note}")
        }
    }
    GlassButton(
        text = if (showFontLicence) "Hide the font licence" else "Show the font licence",
        onClick = { showFontLicence = !showFontLicence },
        style = GlassButtonStyle.Secondary,
        leadingIcon = GoFlowIcons.Document,
        modifier = Modifier.fillMaxWidth(),
    )
    if (showFontLicence) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(fontLicence, style = GoFlowTheme.typography.bodySmall, color = GoFlowTheme.colors.textSecondary)
        }
    }
}
