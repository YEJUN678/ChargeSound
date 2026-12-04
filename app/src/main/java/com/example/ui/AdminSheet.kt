package com.example.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminBackend
import com.example.ui.theme.ElectricCyan
import kotlinx.coroutines.launch

/**
 * 관리자 페이지 — About 시트에서 앱 이름을 7번 탭하고 PIN 을 입력하면 열립니다.
 *
 * 구조: PIN 게이트 → 사용자 목록 → 사용자 상세(선물/회수/공지).
 * 스크롤은 [SheetScaffold] 의 세로 스크롤을 그대로 씁니다
 * (시트 안에 LazyColumn 을 넣으면 infinite height 로 크래시합니다).
 */
@Composable
fun AdminSheet(onDismiss: () -> Unit) {
    var unlocked by remember { mutableStateOf(false) }

    SheetScaffold(titleRes = R.string.admin_title, onDismiss = onDismiss) {
        if (!unlocked) {
            AdminPinGate(
                onUnlock = { unlocked = true },
                onCancel = onDismiss
            )
        } else {
            AdminPanel()
        }
    }
}

/** PIN 입력 게이트. 틀리면 안내 문구만 바뀌고 입력값은 유지됩니다. */
@Composable
private fun AdminPinGate(
    onUnlock: () -> Unit,
    onCancel: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }

    Text(
        text = stringResource(R.string.admin_pin_hint),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    Spacer(Modifier.height(12.dp))
    OutlinedTextField(
        value = pin,
        onValueChange = {
            pin = it
            wrong = false
        },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        isError = wrong,
        label = { Text(stringResource(R.string.admin_pin_title)) },
        modifier = Modifier.fillMaxWidth()
    )
    if (wrong) {
        Spacer(Modifier.height(6.dp))
        Text(
            text = stringResource(R.string.admin_pin_wrong),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
    Spacer(Modifier.height(16.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onCancel) {
            Text(stringResource(R.string.btn_cancel))
        }
        Button(
            onClick = {
                if (pin.trim() == AdminBackend.ADMIN_PIN) onUnlock() else wrong = true
            },
            colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan)
        ) {
            Text(stringResource(R.string.btn_confirm))
        }
    }
}

/** 사용자 목록 + 상세 + 선물/공지 액션 패널. */
@Composable
private fun AdminPanel() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var users by remember { mutableStateOf<List<AdminBackend.AdminUser>?>(null) }
    var loading by remember { mutableStateOf(false) }
    var loadFailed by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<AdminBackend.AdminUser?>(null) }
    var grantTarget by remember { mutableStateOf<AdminBackend.AdminUser?>(null) }
    var noticeTarget by remember { mutableStateOf<AdminBackend.AdminUser?>(null) }
    var showGlobalNotice by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    fun reload() {
        if (!AdminBackend.isEnabled()) return
        loading = true
        loadFailed = false
        scope.launch {
            val list = AdminBackend.adminList()
            users = list
            loadFailed = list == null
            loading = false
        }
    }

    LaunchedEffect(Unit) {
        if (AdminBackend.isEnabled()) reload()
    }

    if (!AdminBackend.isEnabled()) {
        Text(
            text = stringResource(R.string.admin_backend_not_configured),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val current = selected

    // 선물 지급 공통 처리 — 성공하면 목록을 새로고칩니다.
    fun grant(target: AdminBackend.AdminUser, kind: String, minutes: Long) {
        val until = if (kind == "permanent") 0L else System.currentTimeMillis() + minutes * 60_000L
        scope.launch {
            val ok = AdminBackend.grant(target.deviceId, kind, until)
            message = context.getString(
                if (ok) R.string.admin_gift_granted else R.string.admin_load_failed
            )
            if (ok) reload()
        }
        grantTarget = null
    }

    if (current != null) {
        AdminUserDetail(
            user = current,
            onBack = { selected = null },
            onGrant = { grantTarget = current },
            onRevoke = {
                scope.launch {
                    val ok = AdminBackend.revoke(current.deviceId)
                    message = context.getString(
                        if (ok) R.string.admin_gift_revoked else R.string.admin_load_failed
                    )
                    if (ok) reload()
                }
            },
            onNotice = { noticeTarget = current }
        )
    } else {
        // ── 목록 헤더: 총 사용자 수 · 새로고침 · 전체 공지 ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(
                    R.string.admin_total_users,
                    users?.size ?: 0
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { reload() }, enabled = !loading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = stringResource(R.string.admin_refresh),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { showGlobalNotice = true }) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = stringResource(R.string.admin_send_notice),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        when {
            loading && users == null -> {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = ElectricCyan, modifier = Modifier.size(28.dp))
                }
            }
            loadFailed && users == null -> {
                Text(
                    text = stringResource(R.string.admin_load_failed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                OutlinedButton(onClick = { reload() }) {
                    Text(stringResource(R.string.admin_refresh))
                }
            }
            users.isNullOrEmpty() -> {
                Text(
                    text = stringResource(R.string.admin_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            else -> {
                users!!.forEach { user ->
                    AdminUserRow(user = user, onClick = { selected = user })
                    Spacer(Modifier.height(8.dp))
                }
            }
        }
    }

    message?.let { text ->
        Spacer(Modifier.height(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = ElectricCyan
        )
    }

    // ── 선물 지급 다이얼로그 ──
    grantTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { grantTarget = null },
            title = { Text(stringResource(R.string.admin_gift_grant)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = target.model.ifEmpty { target.deviceId.take(8) },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    GrantOption(stringResource(R.string.admin_gift_1h)) {
                        grant(target, "adfree", 60L)
                    }
                    GrantOption(stringResource(R.string.admin_gift_1d)) {
                        grant(target, "adfree", 60L * 24)
                    }
                    GrantOption(stringResource(R.string.admin_gift_7d)) {
                        grant(target, "adfree", 60L * 24 * 7)
                    }
                    GrantOption(stringResource(R.string.admin_gift_permanent)) {
                        grant(target, "permanent", 0L)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { grantTarget = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    // ── 사용자별 공지 ──
    noticeTarget?.let { target ->
        NoticeDialog(
            title = stringResource(R.string.admin_per_user_notice),
            onDismiss = { noticeTarget = null },
            onSend = { text ->
                scope.launch {
                    val ok = AdminBackend.notice(target.deviceId, text)
                    message = context.getString(
                        if (ok) R.string.admin_notice_sent else R.string.admin_load_failed
                    )
                }
                noticeTarget = null
            }
        )
    }

    // ── 전체 공지 ──
    if (showGlobalNotice) {
        NoticeDialog(
            title = stringResource(R.string.admin_send_notice),
            onDismiss = { showGlobalNotice = false },
            onSend = { text ->
                scope.launch {
                    val ok = AdminBackend.notice("all", text)
                    message = context.getString(
                        if (ok) R.string.admin_notice_sent else R.string.admin_load_failed
                    )
                }
                showGlobalNotice = false
            }
        )
    }

}

/** 목록 한 줄 — 모델 · OS · 앱 버전 · 최근 접속 · 선물 상태. */
@Composable
private fun AdminUserRow(
    user: AdminBackend.AdminUser,
    onClick: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Person,
                        contentDescription = null,
                        tint = ElectricCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = user.model.ifEmpty { user.deviceId.take(8) },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                GiftBadge(user.giftKind)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Android ${user.os} · v${user.appVersion} · ${user.lastSeen}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** 선물 상태 배지. */
@Composable
private fun GiftBadge(kind: String) {
    val label = when (kind) {
        "permanent" -> stringResource(R.string.admin_gift_kind_permanent)
        "adfree" -> stringResource(R.string.admin_gift_kind_adfree)
        else -> return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = Icons.Default.CardGiftcard,
            contentDescription = null,
            tint = ElectricCyan,
            modifier = Modifier.size(12.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = ElectricCyan
        )
    }
}

/** 사용자 상세 — 폰 정보 + 선물/회수/공지 액션. */
@Composable
private fun AdminUserDetail(
    user: AdminBackend.AdminUser,
    onBack: () -> Unit,
    onGrant: () -> Unit,
    onRevoke: () -> Unit,
    onNotice: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.btn_cancel),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = stringResource(R.string.admin_detail_title),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
    Spacer(Modifier.height(8.dp))

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            DetailRow(stringResource(R.string.admin_field_device), user.deviceId)
            DetailRow(
                stringResource(R.string.admin_field_model),
                "${user.manufacturer} ${user.model}".trim()
            )
            DetailRow(
                stringResource(R.string.admin_field_os, user.sdk),
                "Android ${user.os}"
            )
            DetailRow(stringResource(R.string.admin_field_app_version), user.appVersion)
            DetailRow(stringResource(R.string.admin_field_locale), user.locale)
            DetailRow(stringResource(R.string.admin_field_first_seen), user.firstSeen)
            DetailRow(stringResource(R.string.admin_field_last_seen), user.lastSeen)
            DetailRow(stringResource(R.string.admin_field_sessions, user.sessions), "")
            DetailRow(
                stringResource(R.string.admin_field_premium),
                stringResource(
                    if (user.premium) R.string.admin_premium_yes else R.string.admin_premium_no
                )
            )
            DetailRow(
                stringResource(R.string.admin_field_adfree, user.adFreeMinutes),
                if (user.giftKind == "permanent") {
                    stringResource(R.string.admin_gift_kind_permanent)
                } else if (user.adFreeMinutes <= 0) {
                    stringResource(R.string.admin_value_none)
                } else {
                    ""
                }
            )
        }
    }

    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = onGrant, modifier = Modifier.weight(1f)) {
            Icon(
                imageVector = Icons.Default.CardGiftcard,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.admin_gift_grant), style = MaterialTheme.typography.labelMedium)
        }
        OutlinedButton(onClick = onRevoke, modifier = Modifier.weight(1f)) {
            Text(stringResource(R.string.admin_gift_revoke), style = MaterialTheme.typography.labelMedium)
        }
    }
    Spacer(Modifier.height(8.dp))
    OutlinedButton(onClick = onNotice, modifier = Modifier.fillMaxWidth()) {
        Icon(
            imageVector = Icons.Default.Notifications,
            contentDescription = null,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.admin_per_user_notice),
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(130.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontFamily = if (label == stringResource(R.string.admin_field_device)) {
                FontFamily.Monospace
            } else {
                FontFamily.Default
            },
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/** 선물 종류 선택 버튼 (선물 지급 다이얼로그 안). */
@Composable
private fun GrantOption(label: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
    }
}

/** 공지 작성 다이얼로그 — 전체/특개 공용. */
@Composable
private fun NoticeDialog(
    title: String,
    onDismiss: () -> Unit,
    onSend: (String) -> Unit
) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.admin_notice_hint)) },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        },
        confirmButton = {
            TextButton(
                onClick = { if (text.isNotBlank()) onSend(text.trim()) },
                enabled = text.isNotBlank()
            ) {
                Text(stringResource(R.string.admin_send_notice))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.btn_cancel))
            }
        }
    )
}
