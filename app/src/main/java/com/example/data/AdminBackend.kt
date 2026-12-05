package com.example.data

import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.util.Locale

/**
 * 관리자 백엔드(Google Apps Script) 클라이언트.
 *
 * 등록/폴링은 앱 실행 시 1회, 관리자 액션은 관리자 시트에서만 호출합니다.
 * [BACKEND_URL] 이 비어 있으면 [isEnabled] 가 false 이고, 모든 요청은
 * 조용히 실패합니다 — 관리자 기능 없는 빌드에서도 안전합니다.
 *
 * 배포 방법: tools/admin-backend/README.md
 */
object AdminBackend {

    private const val TAG = "AdminBackend"

    /** 배포한 Apps Script 웹 앱 URL. 비어 있으면 관리자 기능 꺼짐. */
    const val BACKEND_URL =
        "https://script.google.com/macros/s/AKfycbyU7chXjjFpSZ38CBtu6XvFiFkniQqohA6f0rni11OfDRfoi9vz6TNI1s16zVwZRLMW/exec"

    /** 관리자 시트 진입 PIN (About 시트에서 앱 이름 7번 탭). */
    const val ADMIN_PIN = "9412"

    /** Apps Script Code.gs 의 ADMIN_TOKEN 과 같아야 합니다. */
    private const val ADMIN_TOKEN = "chargesound-admin-2026"

    private const val CONNECT_TIMEOUT_MS = 10_000
    private const val READ_TIMEOUT_MS = 30_000

    /** 전체 요청 제한 — Apps Script 콜드스타트 + 시트 생성은 10초 넘기도 합니다. */
    private const val TOTAL_TIMEOUT_MS = 40_000L

    fun isEnabled(): Boolean = BACKEND_URL.isNotBlank()

    /** 서버에서 내려준 선물. kind: adfree / permanent / revoked */
    data class Gift(val kind: String, val until: Long, val at: Long)

    data class Notice(val id: String, val text: String)

    data class SyncResult(val gift: Gift?, val notice: Notice?)

    /** 관리자 목록에 뜨는 사용자 한 명. */
    data class AdminUser(
        val deviceId: String,
        val firstSeen: String,
        val lastSeen: String,
        val model: String,
        val manufacturer: String,
        val sdk: Int,
        val os: String,
        val appVersion: String,
        val locale: String,
        val sessions: Int,
        val premium: Boolean,
        val adFreeMinutes: Int,
        val giftKind: String,
        val giftUntil: Long,
        val giftAt: Long
    )

    /**
     * 기기 등록 + 선물/공지 확인 — 앱 실행 시 1회 호출합니다.
     * 회신은 "아직 이 기기가 모르는" 선물/공지만 담겨 있습니다.
     */
    suspend fun register(
        deviceId: String,
        settings: ChargeSettings,
        ackGiftAt: Long,
        ackNoticeId: String
    ): SyncResult? {
        val now = System.currentTimeMillis()
        val adFreeMinutes = if (settings.adminGiftKind == "permanent") {
            -1
        } else {
            ((settings.adFreeUntil - now) / 60_000L).coerceAtLeast(0L).toInt()
        }
        val payload = JSONObject()
            .put("action", "register")
            .put("deviceId", deviceId)
            .put("model", Build.MODEL ?: "")
            .put("manufacturer", Build.MANUFACTURER ?: "")
            .put("sdk", Build.VERSION.SDK_INT)
            .put("os", Build.VERSION.RELEASE ?: "")
            .put("appVersion", buildVersionName())
            .put("locale", Locale.getDefault().language)
            .put("sessions", settings.completedChargeSessions)
            .put("premium", settings.premiumUnlocked)
            .put("adFreeMinutes", adFreeMinutes)
            .put("ackGiftAt", ackGiftAt)
            .put("ackNoticeId", ackNoticeId)
        return parseSync(request(payload))
    }

    /** 관리자: 사용자 전체 목록. 실패 시 null, 성공 시 목록(비어 있을 수 있음). */
    suspend fun adminList(): List<AdminUser>? {
        val json = request(
            JSONObject()
                .put("action", "adminList")
                .put("token", ADMIN_TOKEN)
        ) ?: return null
        if (!json.optBoolean("ok")) return null
        val array = json.optJSONArray("devices") ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            AdminUser(
                deviceId = o.optString("deviceId"),
                firstSeen = o.optString("firstSeen"),
                lastSeen = o.optString("lastSeen"),
                model = o.optString("model"),
                manufacturer = o.optString("manufacturer"),
                sdk = o.optInt("sdk"),
                os = o.optString("os"),
                appVersion = o.optString("appVersion"),
                locale = o.optString("locale"),
                sessions = o.optInt("sessions"),
                premium = o.optBoolean("premium"),
                adFreeMinutes = o.optInt("adFreeMinutes"),
                giftKind = o.optString("giftKind"),
                giftUntil = o.optLong("giftUntil"),
                giftAt = o.optLong("giftAt")
            )
        }
    }

    /** 관리자: 선물 지급. kind = "adfree" | "permanent" */
    suspend fun grant(deviceId: String, kind: String, until: Long): Boolean =
        requestOk(
            JSONObject()
                .put("action", "grant")
                .put("token", ADMIN_TOKEN)
                .put("deviceId", deviceId)
                .put("kind", kind)
                .put("until", until)
        )

    /** 관리자: 선물 회수. */
    suspend fun revoke(deviceId: String): Boolean =
        requestOk(
            JSONObject()
                .put("action", "revoke")
                .put("token", ADMIN_TOKEN)
                .put("deviceId", deviceId)
        )

    /** 관리자: **전체 사용자**에게 일괄 선물 지급. */
    suspend fun grantAll(kind: String, until: Long): Boolean =
        requestOk(
            JSONObject()
                .put("action", "grantAll")
                .put("token", ADMIN_TOKEN)
                .put("kind", kind)
                .put("until", until)
        )

    /** 관리자: **전체 사용자**의 선물 일괄 회수. */
    suspend fun revokeAll(): Boolean =
        requestOk(
            JSONObject()
                .put("action", "revokeAll")
                .put("token", ADMIN_TOKEN)
        )

    /** 관리자: 공지 보내기. target = "all" 또는 deviceId */
    suspend fun notice(target: String, text: String): Boolean =
        requestOk(
            JSONObject()
                .put("action", "notice")
                .put("token", ADMIN_TOKEN)
                .put("target", target)
                .put("text", text)
        )

    // ── 내부 ──

    private fun buildVersionName(): String = try {
        val clazz = Class.forName("com.example.BuildConfig")
        clazz.getField("VERSION_NAME").get(null) as? String ?: ""
    } catch (_: Exception) {
        ""
    }

    private suspend fun requestOk(payload: JSONObject): Boolean =
        request(payload)?.optBoolean("ok") == true

    /**
     * 백엔드 요청 — **GET + 쿼리 파라미터**로 보냅니다.
     *
     * Apps Script 웹 앱은 POST 에게 항상 302 리다이렉트를 돌려주는데,
     * 표준 HTTP 클라이언트는 그곳에서 POST 본문을 버리고 GET으로 재요청합니다.
     * 그 결과 서버에 빈 본문이 도달해 `bad json` 오류가 났습니다.
     * GET 은 본문이 필요 없어 리다이렉트를 그대로 통과합니다.
     */
    private suspend fun request(payload: JSONObject): JSONObject? =
        withContext(Dispatchers.IO) {
            withTimeoutOrNull(TOTAL_TIMEOUT_MS) {
                try {
                    val query = StringBuilder()
                    val keys = payload.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (query.isNotEmpty()) query.append('&')
                        query.append(URLEncoder.encode(key, "UTF-8"))
                        query.append('=')
                        query.append(URLEncoder.encode(payload.get(key).toString(), "UTF-8"))
                    }
                    val conn = URL("$BACKEND_URL?$query").openConnection() as HttpURLConnection
                    conn.connectTimeout = CONNECT_TIMEOUT_MS
                    conn.readTimeout = READ_TIMEOUT_MS
                    conn.requestMethod = "GET"
                    conn.instanceFollowRedirects = true
                    val code = conn.responseCode
                    if (code !in 200..299) {
                        Log.w(TAG, "backend returned $code")
                        conn.disconnect()
                        return@withTimeoutOrNull null
                    }
                    val body = conn.inputStream.bufferedReader().use { it.readText() }
                    conn.disconnect()
                    JSONObject(body)
                } catch (e: Exception) {
                    Log.w(TAG, "backend request failed: ${e.message}")
                    null
                }
            }
        }

    private fun parseSync(json: JSONObject?): SyncResult? {
        if (json == null || !json.optBoolean("ok")) return null
        val gift = json.optJSONObject("gift")?.let {
            Gift(
                kind = it.optString("kind"),
                until = it.optLong("until"),
                at = it.optLong("at")
            )
        }
        val notice = json.optJSONObject("notice")?.let {
            Notice(id = it.optString("id"), text = it.optString("text"))
        }
        return SyncResult(gift, notice)
    }
}
