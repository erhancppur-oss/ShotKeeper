package com.maximasoft.shotkeeper.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwipeLeft
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.maximasoft.shotkeeper.App
import com.maximasoft.shotkeeper.R
import com.maximasoft.shotkeeper.ads.BannerAd
import com.maximasoft.shotkeeper.data.ShotEntity
import com.maximasoft.shotkeeper.work.Notifier

enum class Tab { LIBRARY, CLEANUP, BIN, SETTINGS }

/** AppCompatActivity so AppCompatDelegate.setApplicationLocales works on every Android version. */
class MainActivity : AppCompatActivity() {
    private val requestedTab = mutableStateOf<Tab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        handle(intent)
        App.of(this).ads.gatherConsent(this)
        setContent {
            AppTheme {
                Root(requestedTab.value) { requestedTab.value = null }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handle(intent)
    }

    private fun handle(intent: Intent?) {
        if (intent?.getStringExtra(Notifier.EXTRA_OPEN) == Notifier.OPEN_BIN) requestedTab.value = Tab.BIN
    }
}

@Composable
private fun Root(requestedTab: Tab?, onTabHandled: () -> Unit) {
    val context = LocalContext.current
    var access by remember { mutableStateOf(Perms.access(context)) }
    LifecycleResumeEffect(Unit) {
        access = Perms.access(context) // the user may change it in system settings
        onPauseOrDispose { }
    }
    if (access == MediaAccess.NONE) {
        PermissionScreen(onResult = {
            access = Perms.access(context)
            if (access != MediaAccess.NONE) App.of(context).onMediaAccessGranted()
        })
    } else {
        MainScaffold(
            limited = access == MediaAccess.PARTIAL,
            requestedTab = requestedTab,
            onTabHandled = onTabHandled,
            onAccessChanged = { access = Perms.access(context) },
        )
    }
}

@Composable
private fun MainScaffold(limited: Boolean, requestedTab: Tab?, onTabHandled: () -> Unit, onAccessChanged: () -> Unit) {
    val context = LocalContext.current
    val vm: MainViewModel = viewModel()
    var tab by rememberSaveable { mutableStateOf(Tab.LIBRARY) }
    var viewing by remember { mutableStateOf<ShotEntity?>(null) }
    val binCount by vm.binCount.collectAsStateWithLifecycle()

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) { tab = requestedTab; onTabHandled() }
    }
    LifecycleResumeEffect(Unit) {
        vm.refreshClock()
        onPauseOrDispose { }
    }

    // One system dialog for the whole batch (none at all with "media management" access).
    var pendingDelete by rememberSaveable { mutableStateOf(LongArray(0)) }
    val deleteLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            vm.onDeleted(pendingDelete.toList())
            Toast.makeText(context, context.getString(R.string.deleted_done, pendingDelete.size), Toast.LENGTH_SHORT).show()
            context.findActivity()?.let { App.of(context).ads.onNaturalBreak(it) }
        }
        pendingDelete = LongArray(0)
    }
    val requestDelete: (List<ShotEntity>) -> Unit = { shots ->
        val batch = shots.take(1000)
        if (batch.isNotEmpty()) {
            val uris = batch.map { Uri.parse(it.uri) }
            val resolver = context.contentResolver
            val pi = if (App.of(context).prefs.useTrash) MediaStore.createTrashRequest(resolver, uris, true)
            else MediaStore.createDeleteRequest(resolver, uris)
            pendingDelete = batch.map { it.mediaId }.toLongArray()
            deleteLauncher.launch(IntentSenderRequest.Builder(pi.intentSender).build())
        }
    }

    val allowAll = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        onAccessChanged()
        App.of(context).onMediaAccessGranted()
    }

    Scaffold(
        bottomBar = {
          Column {
            if (tab != Tab.CLEANUP) BannerAd(App.of(context).ads)
            NavigationBar {
                NavItem(tab == Tab.LIBRARY, R.string.tab_library, { Icon(Icons.Default.PhotoLibrary, null) }) { tab = Tab.LIBRARY }
                NavItem(tab == Tab.CLEANUP, R.string.tab_cleanup, { Icon(Icons.Default.SwipeLeft, null) }) { tab = Tab.CLEANUP }
                NavItem(tab == Tab.BIN, R.string.tab_bin, {
                    BadgedBox(badge = { if (binCount > 0) Badge { Text("$binCount") } }) { Icon(Icons.Default.AutoDelete, null) }
                }) { tab = Tab.BIN }
                NavItem(tab == Tab.SETTINGS, R.string.tab_settings, { Icon(Icons.Default.Settings, null) }) { tab = Tab.SETTINGS }
            }
          }
        },
    ) { padding ->
        Box(Modifier.padding(padding)) {
            when (tab) {
                Tab.LIBRARY -> LibraryScreen(vm, limited, { allowAll.launch(Perms.mediaPermissions()) }) { viewing = it }
                Tab.CLEANUP -> CleanupScreen(vm) { viewing = it }
                Tab.BIN -> BinScreen(vm, requestDelete) { viewing = it }
                Tab.SETTINGS -> SettingsScreen(vm)
            }
        }
    }
    viewing?.let { ShotViewer(it, vm) { viewing = null } }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.NavItem(
    selected: Boolean,
    label: Int,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
) {
    NavigationBarItem(selected = selected, onClick = onClick, icon = icon, label = { Text(stringResource(label)) })
}
