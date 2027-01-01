package os.student.focus

import android.Manifest
import android.app.role.RoleManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import os.student.focus.ui.BlockingScreen
import os.student.focus.ui.DashboardScreen
import os.student.focus.ui.DrawerScreen
import os.student.focus.ui.FocusPanel
import os.student.focus.ui.FocusTheme
import os.student.focus.ui.FolderDialog
import os.student.focus.ui.HomeScreen
import os.student.focus.ui.MainViewModel
import os.student.focus.ui.Screen
import os.student.focus.ui.SettingsScreen
import os.student.focus.ui.ShieldScreen
import os.student.focus.ui.ThemeScreen
import os.student.focus.ui.YoutubeScreen

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()
    private val host by lazy { AppWidgetHost(this, 1024) }
    private var pendingWidget = -1

    private val widgetPicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val id = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, pendingWidget) ?: pendingWidget
        if (result.resultCode == RESULT_OK && id != -1) vm.setSystemWidget(id, false) else if (id != -1) host.deleteAppWidgetId(id)
    }

    private val rolePicker = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { }
    private val notifyPicker = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= 33) notifyPicker.launch(Manifest.permission.POST_NOTIFICATIONS)
        setContent {
            val spec by vm.theme.collectAsState()
            val screen by vm.screen.collectAsState()
            val message by vm.message.collectAsState()
            FocusTheme(spec) {
                Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
                    when (screen) {
                        Screen.Home -> HomeScreen(vm, host)
                        Screen.Drawer -> DrawerScreen(vm)
                        Screen.Dashboard -> DashboardScreen(vm)
                        Screen.Focus -> FocusPanel(vm)
                        Screen.Settings -> SettingsScreen(vm, ::pickWidget, ::requestHome)
                        Screen.Themes -> ThemeScreen(vm)
                        Screen.Blocking -> BlockingScreen(vm)
                        Screen.Youtube -> YoutubeScreen(vm)
                        Screen.Shield -> ShieldScreen(vm)
                    }
                    if (screen == Screen.Home && message?.startsWith("folder:") == true) {
                        Box(Modifier.align(Alignment.BottomCenter).padding(12.dp)) { FolderDialog(vm) }
                    } else if (!message.isNullOrBlank() && message?.startsWith("folder:") != true) {
                        Text(
                            message.orEmpty(),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(16.dp),
                        )
                    }
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        host.startListening()
    }

    override fun onStop() {
        host.stopListening()
        super.onStop()
    }

    private fun pickWidget() {
        val id = host.allocateAppWidgetId()
        pendingWidget = id
        val intent = Intent(AppWidgetManager.ACTION_APPWIDGET_PICK).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        widgetPicker.launch(intent)
    }

    private fun requestHome() {
        if (Build.VERSION.SDK_INT >= 29) {
            val roles = getSystemService(RoleManager::class.java)
            if (roles != null && roles.isRoleAvailable(RoleManager.ROLE_HOME) && !roles.isRoleHeld(RoleManager.ROLE_HOME)) {
                rolePicker.launch(roles.createRequestRoleIntent(RoleManager.ROLE_HOME))
                return
            }
        }
        startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    }
}
