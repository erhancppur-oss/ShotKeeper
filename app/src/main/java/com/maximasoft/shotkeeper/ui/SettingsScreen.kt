package com.maximasoft.shotkeeper.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.maximasoft.shotkeeper.App
import com.maximasoft.shotkeeper.R
import java.util.Locale

@Composable
fun SettingsScreen(vm: MainViewModel) {
    val context = LocalContext.current
    val prefs = remember { App.of(context).prefs }
    var notify by remember { mutableStateOf(prefs.notifyNew) }
    var trash by remember { mutableStateOf(prefs.useTrash) }
    var showLanguages by remember { mutableStateOf(false) }
    var canManage by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        canManage = Build.VERSION.SDK_INT >= 31 && MediaStore.canManageMedia(context)
        onPauseOrDispose { }
    }

    val currentTag = AppCompatDelegate.getApplicationLocales().toLanguageTags()
    val currentName = LANGUAGES.firstOrNull { sameLanguage(it.first, currentTag) }?.second
        ?: stringResource(R.string.language_system)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_language)) },
            supportingContent = { Text(currentName) },
            leadingContent = { Icon(Icons.Default.Language, null) },
            modifier = Modifier.clickable { showLanguages = true },
        )
        HorizontalDivider()
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_notify)) },
            supportingContent = { Text(stringResource(R.string.settings_notify_desc)) },
            leadingContent = { Icon(Icons.Default.Notifications, null) },
            trailingContent = { Switch(notify, { notify = it; prefs.notifyNew = it }) },
        )
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_trash)) },
            supportingContent = { Text(stringResource(R.string.settings_trash_desc)) },
            leadingContent = { Icon(Icons.Default.DeleteSweep, null) },
            trailingContent = { Switch(trash, { trash = it; prefs.useTrash = it }) },
        )
        if (Build.VERSION.SDK_INT >= 31) {
            ListItem(
                headlineContent = { Text(stringResource(R.string.settings_manage_media)) },
                supportingContent = { Text(stringResource(R.string.settings_manage_media_desc)) },
                leadingContent = { Icon(Icons.Default.Security, null) },
                trailingContent = { Switch(canManage, null) },
                modifier = Modifier.clickable {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_MANAGE_MEDIA, Uri.parse("package:${context.packageName}")),
                    )
                },
            )
        }
        ListItem(
            headlineContent = { Text(stringResource(R.string.settings_rescan)) },
            leadingContent = { Icon(Icons.Default.Refresh, null) },
            modifier = Modifier.clickable { vm.rescan() },
        )
        val ads = App.of(context).ads
        if (ads.privacyOptionsRequired) {
            ListItem(
                headlineContent = { Text(stringResource(R.string.ad_privacy)) },
                leadingContent = { Icon(Icons.Default.PrivacyTip, null) },
                modifier = Modifier.clickable { context.findActivity()?.let(ads::showPrivacyOptions) },
            )
        }
        HorizontalDivider()
        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Lock, null, tint = MaterialTheme.colorScheme.primary)
            Text(
                stringResource(R.string.settings_privacy),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 12.dp),
            )
        }
    }

    if (showLanguages) {
        AlertDialog(
            onDismissRequest = { showLanguages = false },
            title = { Text(stringResource(R.string.settings_language)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    LanguageRow(stringResource(R.string.language_system), currentTag.isEmpty()) {
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.getEmptyLocaleList())
                        showLanguages = false
                    }
                    LANGUAGES.forEach { (tag, name) ->
                        LanguageRow(name, currentTag.isNotEmpty() && sameLanguage(tag, currentTag)) {
                            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                            showLanguages = false
                        }
                    }
                }
            },
            confirmButton = { TextButton({ showLanguages = false }) { Text(stringResource(R.string.close)) } },
        )
    }
}

/** "in" and "id" are both Indonesian; "zh-CN" vs "zh-Hans-CN" etc. compare by language only. */
private fun sameLanguage(a: String, b: String): Boolean {
    if (b.isEmpty()) return false
    fun lang(t: String) = Locale.forLanguageTag(t.substringBefore(',')).language.let { if (it == "id") "in" else it }
    return lang(a) == lang(b)
}

@Composable
private fun LanguageRow(name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected, onClick = onClick).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected, null)
        Text(name, Modifier.padding(start = 12.dp))
    }
}
