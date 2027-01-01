package com.specttre404.lastxwave.ui.common

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.specttre404.lastxwave.BuildConfig
import com.specttre404.lastxwave.data.feedback.DirectGitHubIssueSubmitter
import com.specttre404.lastxwave.data.feedback.FeatureCategory
import com.specttre404.lastxwave.data.feedback.GitHubFeatureRequestClient
import com.specttre404.lastxwave.ui.theme.LocalDisplayOptics
import com.specttre404.lastxwave.ui.theme.LocalPitchBlackOled
import com.specttre404.lastxwave.util.SafeExternalIntents
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeatureRequestSheet(
    onDismiss: () -> Unit,
    directSubmitter: DirectGitHubIssueSubmitter? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val optics = LocalDisplayOptics.current
    val isPitchBlack = LocalPitchBlackOled.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState()

    var selectedCategory by remember { mutableStateOf(FeatureCategory.OTHER) }
    var titleInput by remember { mutableStateOf("") }
    var descriptionInput by remember { mutableStateOf("") }
    var includeDeviceInfo by remember { mutableStateOf(true) }
    var tokenInput by remember { mutableStateOf("") }
    var showTokenField by remember { mutableStateOf(false) }

    var isSubmitting by remember { mutableStateOf(false) }
    var directResultUrl by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        scrimColor = Color.Black.copy(alpha = 0.48f),
        containerColor = if (isPitchBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        contentWindowInsets = { WindowInsets(0) },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("Request a Feature", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Black)
                        Text("Specttre404/LastXWave GitHub Repo", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            Text("Category", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(FeatureCategory.entries) { cat ->
                    val isSelected = cat == selectedCategory
                    Surface(
                        onClick = { selectedCategory = cat },
                        shape = CircleShape,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    ) {
                        Text(cat.label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
            }

            OutlinedTextField(
                value = titleInput,
                onValueChange = { titleInput = it },
                label = { Text("Feature Title") },
                placeholder = { Text("e.g. Add 32-bit Float Output Router") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            )

            OutlinedTextField(
                value = descriptionInput,
                onValueChange = { descriptionInput = it },
                label = { Text("Detailed Description") },
                placeholder = { Text("Describe how this feature should work...") },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = RoundedCornerShape(14.dp),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Attach Device & Build Info", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    Text("Version v${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, ${optics.activeRefreshRateHz.toInt()}Hz", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = includeDeviceInfo, onCheckedChange = { includeDeviceInfo = it })
            }

            if (directResultUrl != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Issue Created on GitHub!", fontWeight = FontWeight.Bold)
                            Text(directResultUrl!!, style = MaterialTheme.typography.labelSmall, fontSize = 11.sp)
                        }
                    }
                }
            }

            errorMessage?.let { msg ->
                Text(msg, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        ExpressiveHaptics.confirm(view)
                        val formattedBody = GitHubFeatureRequestClient.formatIssueBody(
                            description = descriptionInput,
                            category = selectedCategory,
                            includeDeviceInfo = includeDeviceInfo,
                            appVersion = "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                            androidVersion = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
                            refreshRateHz = optics.activeRefreshRateHz.toInt(),
                            colorSpace = optics.activeColorSpace,
                        )

                        if (showTokenField && tokenInput.isNotBlank() && directSubmitter != null) {
                            scope.launch {
                                isSubmitting = true
                                val res = directSubmitter.submitDirectToGitHub(
                                    personalAccessToken = tokenInput,
                                    title = titleInput.ifBlank { "Feature Request: ${selectedCategory.label}" },
                                    body = formattedBody,
                                    category = selectedCategory,
                                )
                                isSubmitting = false
                                if (res.isSuccess) {
                                    directResultUrl = res.getOrNull()
                                } else {
                                    errorMessage = res.exceptionOrNull()?.message
                                }
                            }
                        } else {
                            val url = GitHubFeatureRequestClient.buildPrefilledIssueUrl(
                                title = titleInput.ifBlank { "Feature Request: ${selectedCategory.label}" },
                                body = formattedBody,
                                category = selectedCategory,
                            )
                            SafeExternalIntents.openSafeWebUrl(context, url, sanitize = false)
                            onDismiss()
                        }
                    },
                    enabled = titleInput.isNotBlank() && !isSubmitting,
                    shape = CircleShape,
                    modifier = Modifier.weight(1f).height(48.dp),
                ) {
                    Icon(if (showTokenField && tokenInput.isNotBlank()) Icons.Filled.Send else Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (showTokenField && tokenInput.isNotBlank()) "Submit API" else "Push to GitHub", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = { showTokenField = !showTokenField },
                    shape = CircleShape,
                    modifier = Modifier.height(48.dp),
                ) {
                    Text(if (showTokenField) "Web Form" else "Token API", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (showTokenField) {
                OutlinedTextField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = { Text("Personal GitHub Token (Optional BYOK)") },
                    placeholder = { Text("github_pat_...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                )
            }
        }
    }
}
