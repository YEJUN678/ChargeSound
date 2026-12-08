package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ChargeScene
import com.example.data.ChargeSettings
import com.example.data.PremiumCatalog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.Slate400
import com.example.ui.theme.Slate600

/**
 * 장면 스튜디오 — 지금의 설정을 이름 붙여 저장하고 다시 부릅니다.
 *
 * ## 잠금 상태
 * 프로 기능입니다. 관리자 선물(pro) 또는 보상형 광고 2회로 열립니다.
 * 잠겨 있어도 **기본 장면 3종은 그대로 적용됩니다** — 저장 기능만 닫혀 있을 뿐
 * 충전 장면 자체는 사라지지 않습니다(광고 정책).
 *
 * 적용 경로는 기본 장면과 [com.example.data.SettingsRepository.applyScene] 을
 * 공유하므로 저장한 장면을 불러도 동작이 어긋나지 않습니다.
 */
@Composable
fun SceneStudioSheet(
    settings: ChargeSettings,
    scenes: List<ChargeScene>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
    onDelete: (String) -> Unit,
    onApply: (ChargeScene) -> Unit,
    onWatchAd: () -> Unit,
) {
    val unlocked = settings.isUnlocked(PremiumCatalog.SCENE_STUDIO_ID)
    var name by remember { mutableStateOf("") }

    SheetScaffold(titleRes = R.string.scene_studio_name, onDismiss = onDismiss) {
        Text(
            text = stringResource(R.string.scene_studio_sub),
            style = MaterialTheme.typography.bodySmall,
            color = Slate400,
            modifier = Modifier.padding(bottom = 14.dp)
        )

        if (unlocked) {
            Text(
                text = stringResource(R.string.scene_studio_save_section),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            OutlinedTextField(
                value = name,
                onValueChange = { if (it.length <= 24) name = it },
                label = { Text(stringResource(R.string.scene_studio_name_label)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    focusedLabelColor = ElectricCyan,
                ),
            )

            Spacer(Modifier.height(8.dp))

            TextButton(
                onClick = {
                    onSave(name)
                    name = ""
                },
                enabled = name.isNotBlank(),
            ) {
                Text(
                    text = stringResource(R.string.scene_studio_save),
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = stringResource(R.string.scene_studio_my_section),
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 6.dp),
            )

            if (scenes.isEmpty()) {
                Text(
                    text = stringResource(R.string.scene_studio_empty),
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate600,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            } else {
                scenes.forEach { scene ->
                    SavedSceneRow(
                        scene = scene,
                        onApply = { onApply(scene) },
                        onDelete = { onDelete(scene.id) },
                    )
                }
            }
        } else {
            StudioLockedPanel(
                title = stringResource(R.string.scene_studio_name),
                lockedText = stringResource(
                    R.string.scene_studio_locked,
                    PremiumCatalog.ADS_REQUIRED_PER_UNLOCK
                ),
                adsWatched = settings.rewardProgress[PremiumCatalog.SCENE_STUDIO_ID] ?: 0,
                adsRequired = PremiumCatalog.ADS_REQUIRED_PER_UNLOCK,
                onWatchAd = onWatchAd,
            )
        }
    }
}

/** 저장한 장면 한 줄 — 이름·요약 + 적용 + 삭제 */
@Composable
private fun SavedSceneRow(
    scene: ChargeScene,
    onApply: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable(onClick = onApply),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = scene.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = scene.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = Slate400,
                )
            }
            TextButton(onClick = onApply) {
                Text(
                    text = stringResource(R.string.scene_studio_apply),
                    color = ElectricCyan,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.scene_studio_delete),
                    tint = Slate400,
                    modifier = Modifier.width(18.dp),
                )
            }
        }
    }
}
