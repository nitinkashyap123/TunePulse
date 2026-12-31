package com.nitinkashyap.spottune.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nitinkashyap.spottune.BuildConfig
import com.nitinkashyap.spottune.data.update.UpdateUiState
import com.nitinkashyap.spottune.ui.theme.PulseElevated
import com.nitinkashyap.spottune.ui.theme.PulseError
import com.nitinkashyap.spottune.ui.theme.PulsePrimary
import com.nitinkashyap.spottune.ui.theme.PulseSecondary
import com.nitinkashyap.spottune.ui.theme.PulseTextPrimary
import com.nitinkashyap.spottune.ui.theme.PulseTextSecondary

@Composable
fun UpdateAvailableDialog(
    state: UpdateUiState,
    onUpdateNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val info = state.availableUpdate ?: return
    val sizeMb = if (info.apkSizeBytes > 0L) {
        " • %.1f MB".format(info.apkSizeBytes / (1024f * 1024f))
    } else ""

    AlertDialog(
        onDismissRequest = { if (!state.isDownloading) onDismiss() },
        containerColor = PulseElevated,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = null,
                tint = PulseSecondary
            )
        },
        title = {
            Text(
                text = "Update Available: ${info.versionTag}",
                color = PulseTextPrimary,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Installed: v${BuildConfig.VERSION_NAME} → New: ${info.versionTag}$sizeMb",
                    color = PulseSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(10.dp))
                if (info.releaseNotes.isNotBlank()) {
                    Text(
                        text = info.releaseNotes.take(280),
                        color = PulseTextSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
                if (state.isDownloading) {
                    LinearProgressIndicator(
                        progress = { state.downloadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = PulseSecondary,
                        trackColor = Color.White.copy(alpha = 0.12f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Downloading update... ${(state.downloadProgress * 100).toInt()}%",
                        color = PulseTextPrimary,
                        fontSize = 12.sp
                    )
                }
                if (state.needsInstallPermission) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Allow \"Install unknown apps\" for TunePulse, then tap Install again.",
                        color = PulseSecondary,
                        fontSize = 12.sp
                    )
                }
                if (!state.errorMessage.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = state.errorMessage,
                        color = PulseError,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onUpdateNow,
                enabled = !state.isDownloading,
                colors = ButtonDefaults.buttonColors(containerColor = PulsePrimary)
            ) {
                Text(
                    text = when {
                        state.isDownloading -> "Downloading..."
                        state.downloadedApkPath != null -> "Install Now"
                        else -> "Update Now"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            if (!state.isDownloading) {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = PulseTextSecondary)
                }
            }
        }
    )
}

