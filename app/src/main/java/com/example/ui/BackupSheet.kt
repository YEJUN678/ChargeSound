package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SettingsBackup
import com.example.data.dataStore
import com.example.ui.theme.ElectricCyan
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 설정·프리셋 전체를 파일로 내보내고/가져오는 시트.
 *
 * 재설치·기기 변경 시 설정이 통째로 날아가는 것을 막는 장치입니다.
 * 내보내기는 JSON 문자열을 SAF(CreateDocument) 로 저장하고,
 * 가져오기는 OpenDocument 로 읽어 DataStore 에 그대로 되돌립니다.
 */
@Composable
fun BackupSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var resultMessage by remember { mutableStateOf<String?>(null) }

    // 파일명은 기기 언어와 무관하게 영숫자로 통일합니다 (저장소 정렬·공유 편의).
    val dateTag = remember {
        SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            resultMessage = try {
                val json = SettingsBackup.exportToJson(context.dataStore)
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("no output stream")
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                context.getString(R.string.backup_export_done)
            } catch (_: Exception) {
                context.getString(R.string.backup_export_failed)
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            resultMessage = try {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: throw IllegalStateException("no input stream")
                val json = stream.use { it.readBytes().toString(Charsets.UTF_8) }
                val applied = SettingsBackup.importFromJson(context.dataStore, json)
                if (applied == null) {
                    context.getString(R.string.backup_import_failed)
                } else {
                    context.getString(R.string.backup_import_done, applied)
                }
            } catch (_: Exception) {
                context.getString(R.string.backup_import_failed)
            }
        }
    }

    SheetScaffold(titleRes = R.string.menu_backup, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.backup_explanation),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(16.dp))

        OutlinedButton(
            onClick = { exportLauncher.launch("chargesound-backup-$dateTag.json") },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.Save,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.backup_export),
                style = MaterialTheme.typography.titleSmall
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        OutlinedButton(
            // 확장자 필터를 거치면 일부 파일 관리자가 .json 을 숨깁니다 — 전부 허용합니다.
            onClick = { importLauncher.launch(arrayOf("*/*")) },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Default.FolderOpen,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(R.string.backup_import),
                style = MaterialTheme.typography.titleSmall
            )
        }

        resultMessage?.let { message ->
            Spacer(modifier = Modifier.height(12.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = message,
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
        }
    }
}
