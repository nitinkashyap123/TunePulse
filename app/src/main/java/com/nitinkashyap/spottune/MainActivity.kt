package com.nitinkashyap.spottune

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.nitinkashyap.spottune.data.update.AppUpdateManager
import com.nitinkashyap.spottune.ui.navigation.SpotTuneNavHost
import com.nitinkashyap.spottune.ui.theme.SpotTuneTheme

class MainActivity : ComponentActivity() {

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ -> }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        requestRuntimePermissionsIfNeeded()

        val app = application as SpotTuneApp
        handleUpdateIntent(intent, app)

        setContent {
            SpotTuneTheme {
                SpotTuneNavHost(
                    repository = app.repository,
                    playerController = app.playerController,
                    updateManager = app.updateManager
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleUpdateIntent(intent, application as SpotTuneApp)
    }

    private fun handleUpdateIntent(intent: Intent?, app: SpotTuneApp) {
        if (intent?.getBooleanExtra(AppUpdateManager.EXTRA_OPEN_UPDATE, false) == true) {
            app.updateManager.openUpdateDialog()
        }
    }

    private fun requestRuntimePermissionsIfNeeded() {
        val perms = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                perms.add(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED
            ) {
                perms.add(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        }
        if (perms.isNotEmpty()) {
            permissionLauncher.launch(perms.toTypedArray())
        }
    }
}

