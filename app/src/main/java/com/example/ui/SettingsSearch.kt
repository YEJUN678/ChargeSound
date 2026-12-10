package com.example.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.AppShapes
import com.example.ui.theme.ElectricCyan

/**
 * 설정 검색 — 상단 돋보기 → 항목 검색 → 해당 탭으로 이동하면서 카드로 스크롤 + 강조.
 *
 * MainScreen 이 [SettingScrollRequest] / [SettingHighlight] 를 들고 있다가
 * [SettingsSearchDialog] 에서 항목을 고르면 탭을 전환해 내려 줍니다.
 * 각 탭은 [searchItem] 으로 감싼 item 에서 자신의 강조 여부를 봅니다.
 */

/** MainScreen 의 selectedTabIndex 값과 맞춰 두어야 합니다. */
const val TAB_SOUND = 0
const val TAB_ANIMATION = 1
const val TAB_BATTERY = 2

/**
 * 검색 결과 한 항목.
 *
 * [itemIndex] 는 해당 탭 LazyColumn 의 item 순서(0부터)와 같아야 합니다.
 * 여러 항목이 같은 [itemIndex] 를 쓸 수 있습니다(한 카드 안에 여러 설정이 있을 때).
 */
data class SettingSearchTarget(
    val tabIndex: Int,
    val itemIndex: Int,
    val title: String,
    val subtitle: String,
    val keywords: String = "",
    /**
     * 탭 스크롤 대신 시트를 바로 열어야 하는 항목.
     *
     * 주간 리포트·장면 스튜디오는 탭이 아니라 다른 시트 안에 있어서
     * itemIndex 로 스크롤할 곳이 없습니다. null 이면 기존대로 탭 이동입니다.
     */
    val openSheet: String? = null,
)

/** 탭 전환 후 해당 item 으로 스크롤하라는 요청. nonce 는 같은 항목을 다시 골라도 다시실행되게 합니다. */
data class SettingScrollRequest(val tabIndex: Int, val itemIndex: Int, val nonce: Int)

/** 스크롤이 끝난 뒤 해당 item 을 강조하라는 요청. nonce 는 강조 타이머를 다시 살립니다. */
data class SettingHighlight(val tabIndex: Int, val itemIndex: Int, val nonce: Int)

/**
 * 검색어와 대조할 항목 목록. [SettingSearchTarget.itemIndex] 를 바꾸면
 * 탭의 item 순서도 함께 바뀌어야 합니다.
 */
@Composable
fun settingSearchIndex(): List<SettingSearchTarget> = listOf(
    // ── 사운드(설정) 탭 ──
    SettingSearchTarget(
        TAB_SOUND, 0,
        stringResource(R.string.sound_enable_title),
        stringResource(R.string.sound_enable_sub),
        "sound on off switch 사운드 켜기 끄기",
    ),
    SettingSearchTarget(
        TAB_SOUND, 1,
        stringResource(R.string.edge_glow_title),
        stringResource(R.string.edge_glow_card_sub),
        "edge glow lighting border overlay 엣지 라이팅 테두리",
    ),
    SettingSearchTarget(
        TAB_SOUND, 2,
        stringResource(R.string.ambient_sound_title),
        stringResource(R.string.ambient_sound_sub),
        "ambient pad background sound 앰비언트 배경음",
    ),
    SettingSearchTarget(
        TAB_SOUND, 3,
        stringResource(R.string.voice_announce_title),
        stringResource(R.string.voice_announce_sub),
        "voice announce tts speech 음성 안내 말",
    ),
    SettingSearchTarget(
        TAB_SOUND, 3,
        stringResource(R.string.voice_studio_name),
        stringResource(R.string.voice_studio_sub),
        "voice studio speed pitch tts rate 목소리 스튜디오 속도 음높이",
    ),
    SettingSearchTarget(
        TAB_SOUND, 4,
        stringResource(R.string.sound_studio_name),
        stringResource(R.string.sound_studio_sub),
        "sound studio speed pitch playback tuning 사운드 스튜디오 재생 속도 음높이",
    ),
    SettingSearchTarget(
        TAB_SOUND, 3,
        stringResource(R.string.level_tone_title),
        stringResource(R.string.level_tone_sub),
        "level tone chime beep 레벨 톤",
    ),
    SettingSearchTarget(
        TAB_SOUND, 3,
        stringResource(R.string.shuffle_title),
        stringResource(R.string.shuffle_sub),
        "shuffle random 셔플 무작위",
    ),
    SettingSearchTarget(
        TAB_SOUND, 4,
        stringResource(R.string.sound_volume_title),
        "",
        "volume sound 볼륨 크기",
    ),
    SettingSearchTarget(
        TAB_SOUND, 5,
        stringResource(R.string.sound_custom_title),
        stringResource(R.string.sound_custom_sub),
        "custom sound mp3 record 내 사운드 직접 녹음",
    ),
    SettingSearchTarget(
        TAB_SOUND, 6,
        stringResource(R.string.sound_presets_title),
        stringResource(R.string.sound_presets_sub),
        "preset effect 프리셋 효과음",
    ),
    SettingSearchTarget(
        TAB_SOUND, 7,
        stringResource(R.string.adfree_card_title),
        stringResource(R.string.adfree_card_desc),
        "ad free premium rewarded 광고 없이 프리미엄",
    ),
    SettingSearchTarget(
        TAB_SOUND, 9,
        stringResource(R.string.vibration_title),
        stringResource(R.string.vibration_sub),
        "vibration haptic 진동",
    ),
    SettingSearchTarget(
        TAB_SOUND, 9,
        stringResource(R.string.haptic_studio_name),
        stringResource(R.string.haptic_studio_sub),
        "haptic studio vibration pattern intensity 햅틱 스튜디오 진동 패턴 강도",
    ),
    SettingSearchTarget(
        TAB_SOUND, 10,
        stringResource(R.string.sound_mixer_title),
        stringResource(R.string.sound_mixer_sub),
        "mixer eq pan channel 믹서 밸런스",
    ),
    SettingSearchTarget(
        TAB_SOUND, 11,
        stringResource(R.string.custom_sounds_title),
        stringResource(R.string.custom_sounds_sub),
        "alert sound complete low battery temperature 알림음 완료 저전력",
    ),
    SettingSearchTarget(
        TAB_SOUND, 12,
        stringResource(R.string.widget_skin_title),
        stringResource(R.string.widget_skin_sub),
        "widget skin theme 위젯 스킨 테마",
    ),
    SettingSearchTarget(
        TAB_SOUND, 13,
        stringResource(R.string.overlay_title_needed),
        stringResource(R.string.overlay_desc_needed),
        "overlay permission display other apps 권한 다른 앱 위에 표시",
    ),

    // ── 애니메이션 탭 ──
    SettingSearchTarget(
        TAB_ANIMATION, 0,
        stringResource(R.string.anim_enable_title),
        stringResource(R.string.anim_enable_sub),
        "animation charging effect 애니메이션 충전 효과",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 1,
        stringResource(R.string.anim_custom_title),
        stringResource(R.string.anim_custom_sub),
        "custom video file 내 영상 직접",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 2,
        stringResource(R.string.anim_duration_title),
        stringResource(R.string.anim_duration_sub),
        "duration seconds slider 재생 시간 초",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 2,
        stringResource(R.string.anim_loop_title),
        stringResource(R.string.anim_loop_sub),
        "loop repeat 반복 재생",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 3,
        stringResource(R.string.anim_builtin_title),
        stringResource(R.string.anim_builtin_sub),
        "builtin built-in video 내장 영상",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 4,
        stringResource(R.string.btn_preview_fullscreen),
        "",
        "fullscreen preview 전체화면 미리보기",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 5,
        stringResource(R.string.cinema_studio_name),
        stringResource(R.string.cinema_studio_sub),
        "cinema studio tint vignette grain bloom color grade 시네마 색조 비네트 그레인",
    ),
    SettingSearchTarget(
        TAB_ANIMATION, 6,
        stringResource(R.string.motion_studio_name),
        stringResource(R.string.motion_studio_sub),
        "motion studio speed animation slow fast 모션 속도 느리게 빠르게",
    ),

    // ── 시트에서 여는 항목 (탭 스크롤 없음) ──
    SettingSearchTarget(
        TAB_BATTERY, 0,
        stringResource(R.string.weekly_report_name),
        stringResource(R.string.weekly_report_sub),
        "weekly report share stats 주간 리포트 공유 요약",
        openSheet = "weekly_report",
    ),
    SettingSearchTarget(
        TAB_SOUND, 0,
        stringResource(R.string.scene_studio_name),
        stringResource(R.string.scene_studio_sub),
        "scene studio save preset 장면 스튜디오 저장 프리셋",
        openSheet = "scene_studio",
    ),
    SettingSearchTarget(
        TAB_BATTERY, 0,
        stringResource(R.string.charge_timeline_name),
        stringResource(R.string.charge_timeline_sub),
        "charge timeline graph history 충전 타임라인 그래프 기록",
        openSheet = "charge_timeline",
    ),
    SettingSearchTarget(
        TAB_BATTERY, 0,
        stringResource(R.string.stats_export_name),
        stringResource(R.string.stats_export_sub),
        "export csv records download 기록 내보내기 저장",
        openSheet = "stats_export",
    ),
    SettingSearchTarget(
        TAB_BATTERY, 0,
        stringResource(R.string.badge_gallery_name),
        stringResource(R.string.badge_gallery_sub),
        "badge achievement medal unlock 충전 배지 업적 메달 달성",
        openSheet = "charge_badges",
    ),
    SettingSearchTarget(
        TAB_BATTERY, 0,
        stringResource(R.string.doctor_name),
        stringResource(R.string.doctor_sub),
        "charge doctor diagnose slow hot temperature 충전 진단 원인 온도",
        openSheet = "charge_doctor",
    ),
    SettingSearchTarget(
        TAB_BATTERY, 0,
        stringResource(R.string.archive_name),
        stringResource(R.string.archive_sub),
        "archive history keep records30day 기록 아카이브 보관30일",
        openSheet = "history_archive",
    ),
)

/**
 * 설정 검색 다이얼로그. 결과를 고르면 [onPick] 으로 돌려 주고 닫습니다.
 * 검색어가 비어 있으면 전체 항목을 목록으로 보여 주므로 설정 인덱스로도 씁니다.
 */
@Composable
fun SettingsSearchDialog(
    onDismiss: () -> Unit,
    onPick: (SettingSearchTarget) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val index = settingSearchIndex()

    val results = remember(query, index) {
        val tokens = query.trim()
            .lowercase()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            index
        } else {
            index.filter { target ->
                val haystack = "${target.title} ${target.subtitle} ${target.keywords}".lowercase()
                tokens.all { haystack.contains(it) }
            }
        }
    }

    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_search_title)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.settings_search_hint)) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = null,
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester),
                )
                Spacer(modifier = Modifier.height(12.dp))
                if (results.isEmpty()) {
                    Text(
                        text = stringResource(R.string.settings_search_no_results),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 12.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        itemsIndexed(results) { _, target ->
                            SettingsSearchResultRow(
                                target = target,
                                onClick = { onPick(target) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        titleContentColor = MaterialTheme.colorScheme.onSurface,
        textContentColor = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SettingsSearchResultRow(
    target: SettingSearchTarget,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = target.title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (target.subtitle.isNotEmpty()) {
                Text(
                    text = target.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            color = ElectricCyan.copy(alpha = 0.15f),
            shape = AppShapes.pill,
        ) {
            Text(
                text = when {
                    // 시트에서 여는 항목 — 어느 메뉴 아래 있는지를 대신 표시합니다.
                    target.openSheet == "weekly_report" -> stringResource(R.string.menu_stats)
                    target.openSheet == "charge_timeline" -> stringResource(R.string.menu_stats)
                    target.openSheet == "stats_export" -> stringResource(R.string.menu_stats)
                    target.openSheet == "charge_badges" -> stringResource(R.string.menu_stats)
                    target.openSheet == "charge_doctor" -> stringResource(R.string.menu_stats)
                    target.openSheet == "history_archive" -> stringResource(R.string.menu_stats)
                    target.openSheet == "scene_studio" -> stringResource(R.string.menu_theme)
                    target.tabIndex == TAB_ANIMATION -> stringResource(R.string.tab_animation)
                    target.tabIndex == TAB_BATTERY -> stringResource(R.string.tab_battery_info)
                    else -> stringResource(R.string.tab_sound)
                },
                style = MaterialTheme.typography.labelSmall,
                color = ElectricCyan,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
        }
    }
}

/**
 * 설정 탭 LazyColumn 의 item — 검색이 지목한 카드에 배경 + 테두리로강조를 그립니다.
 *
 * [index] 는 해당 탭의 item 순서(0부터)와 같아야 하고, [tabIndex] 는
 * [SettingHighlight.tabIndex] 와 비교되는 값입니다.
 */
fun LazyListScope.searchItem(
    index: Int,
    tabIndex: Int,
    highlight: SettingHighlight?,
    content: @Composable LazyItemScope.() -> Unit,
) = item {
    val active = highlight != null &&
        highlight.tabIndex == tabIndex &&
        highlight.itemIndex == index
    Box(
        modifier = Modifier.then(
            if (active) {
                Modifier
                    .background(ElectricCyan.copy(alpha = 0.12f), AppShapes.md)
                    .border(2.dp, ElectricCyan, AppShapes.md)
            } else {
                Modifier
            },
        ),
    ) {
        content()
    }
}
