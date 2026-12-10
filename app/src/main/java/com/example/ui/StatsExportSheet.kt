package com.example.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.data.ChargeRecord
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 기록 내보내기 — 충전 기록을 CSV 파일로 만들어 외부로 보냅니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있을 때는 잠금 패널만 나오고, 통계 화면과 기록은 그대로 씁니다
 * (광고 정책 — 광고를 거부해도 기록은 계속 남습니다).
 *
 * ## 왜 설정 백업과 다른가
 * [com.example.data.SettingsBackup] 은 **설정**을 JSON으로 내보내는 무료 기능이고,
 * 이쪽은 **충전 기록**을 표로 내보냅니다. 스프레드시트로 옮겨 보려는 사람에게
 * 필요하지, 설정을 옮길 때는 쓸모가 없어 분리했습니다.
 *
 * 파일은 SAF 문서 생성기로 고르는 위치에만 쓰이며, 앱은 그 파일을 다시 읽지
 * 않습니다 — 내보낸 뒤의 소유권은 사용자에게 있습니다.
 */
@Composable
fun StatsExportSheet(
    settings: ChargeSettings,
    records: List<ChargeRecord>,
    onDismiss: () -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.STATS_EXPORT_ID)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var resultMessage by remember { mutableStateOf<String?>(null) }

    // 파일명은 기기 언어와 무관하게 영숫자로 통일합니다 (저장소 정렬·공유 편의).
    val dateTag = remember {
        SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date())
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            resultMessage = try {
                val csv = buildCsv(records)
                val stream = context.contentResolver.openOutputStream(uri)
                    ?: throw IllegalStateException("no output stream")
                stream.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                context.getString(R.string.stats_export_done, records.size)
            } catch (_: Exception) {
                context.getString(R.string.stats_export_failed)
            }
        }
    }

    SheetScaffold(titleRes = R.string.stats_export_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.stats_export_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            if (records.isEmpty()) {
                Text(
                    text = stringResource(R.string.stats_export_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Slate600,
                    modifier = Modifier.padding(vertical = 24.dp),
                )
            } else {
                Button(
                    onClick = { exportLauncher.launch("chargesound-charges-$dateTag.csv") },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Default.UploadFile,
                        contentDescription = null,
                        modifier = Modifier.height(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.stats_export_button, records.size),
                        style = MaterialTheme.typography.titleSmall,
                    )
                }

                resultMessage?.let { message ->
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodySmall,
                        color = Slate600,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.stats_export_note),
                style = MaterialTheme.typography.labelSmall,
                color = Slate600,
            )
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.stats_export_name),
                lockedText = stringResource(
                    R.string.stats_export_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.STATS_EXPORT_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/**
 * CSV 본문을 만듭니다.
 *
 * - 표 머리글은 영문으로 고정합니다. 스프레드시트 열 이름은 언어와 무관해야
 *   다른 사람이 열어도 쓸 수 있습니다.
 * - 값은 모두 ASCII/숫자라 따옴표 이스케이프가 필요 없지만, 나중에 한글이
 *   들어갈 수 있는 열이 생기더라도 안전하도록 [csvCell] 을 거칩니다.
 * - 빈 값(측정 안 됸)은 빈 칸으로 둡니다 — 0으로 쓰면 "0% per hour"라는
 *   거짓말이 됩니다.
 */
private fun buildCsv(records: List<ChargeRecord>): String {
    val started = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
    val sb = StringBuilder()
    // Excel 이 한글 열을 깨지 않도록 UTF-8 BOM 을 붙입니다.
    sb.append('\uFEFF')
    sb.appendLine("started_at,ended_at,start_percent,end_percent,gained_percent,duration_min,percent_per_hour,peak_temp_c,plug_type,alarm_reached")

    records.sortedByDescending { it.startedAt }.forEach { r ->
        val rate = r.percentPerHour
        sb.append(csvCell(started.format(Date(r.startedAt)))).append(',')
        sb.append(csvCell(started.format(Date(r.endedAt)))).append(',')
        sb.append(r.startLevel).append(',')
        sb.append(r.endLevel).append(',')
        sb.append(r.gainedPercent).append(',')
        sb.append(r.durationMillis / 60_000L).append(',')
        sb.append(rate?.let { String.format(Locale.US, "%.1f", it) } ?: "").append(',')
        sb.append(String.format(Locale.US, "%.1f", r.peakTempC)).append(',')
        sb.append(csvCell(r.plugType)).append(',')
        sb.appendLine(if (r.reachedAlarmTarget) "yes" else "no")
    }
    return sb.toString()
}

/** CSV 셀 하나 — 쉼표·따옴표·개행이 나오면 따옴표로 감쌉니다. */
private fun csvCell(value: String): String =
    if (value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
        "\"" + value.replace("\"", "\"\"") + "\""
    } else {
        value
    }
