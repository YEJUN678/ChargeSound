package com.example.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONObject

/**
 * 설정 전체 백업/복원 — DataStore 에 저장된 모든 항목을 JSON 으로 덤프합니다.
 *
 * 장점: 새 설정이 추가되면 이 형식이 **자동으로 포함**됩니다.
 * (백업 형식에 설정 목록을 하나하나 적어두면 새 설정마다 백업이 어긋납니다.)
 *
 * 각 항목은 `{키 이름, 타입 태그, 값}` 으로 저장하며, 타입 태그로 복원 시
 * 올바른 Preferences.Key 생성자(BOOLEAN/INT/LONG/FLOAT/STRING)를 고릅니다.
 * 사운드·영상 같은 미디어 **파일 자체**는 포함하지 않습니다 — 기기마다
 * 경로가 다르기 때문입니다. 복원 후 경로가 비면 설정에서 다시 고르면 됩니다.
 */
object SettingsBackup {

    /** 형식 버전 — 이 값이 다르면 복원을 거부합니다. */
    private const val FORMAT_VERSION = 1

    private const val FIELD_APP = "app"
    private const val FIELD_FORMAT = "format"
    private const val FIELD_ENTRIES = "entries"
    private const val FIELD_KEY = "k"
    private const val FIELD_TYPE = "t"
    private const val FIELD_VALUE = "v"

    /** 현재 설정 전체를 JSON 문자열로 만듭니다. */
    suspend fun exportToJson(dataStore: DataStore<Preferences>): String {
        val prefs = dataStore.data.first()
        val root = JSONObject()
        root.put(FIELD_APP, "com.chargesound.app")
        root.put(FIELD_FORMAT, FORMAT_VERSION)

        val entries = JSONArray()
        prefs.asMap().forEach { (key, value) ->
            val entry = JSONObject()
            entry.put(FIELD_KEY, key.name)
            when (value) {
                is Boolean -> {
                    entry.put(FIELD_TYPE, "b")
                    entry.put(FIELD_VALUE, value)
                }
                is Int -> {
                    entry.put(FIELD_TYPE, "i")
                    entry.put(FIELD_VALUE, value)
                }
                is Long -> {
                    entry.put(FIELD_TYPE, "l")
                    entry.put(FIELD_VALUE, value)
                }
                is Float -> {
                    entry.put(FIELD_TYPE, "f")
                    // JSON 숫자는 double 이라 Float 을 그대로 넣으면
                    // 소수점 표현이 달라질 수 있습니다 — double 로 눌러 저장합니다.
                    entry.put(FIELD_VALUE, value.toDouble())
                }
                is String -> {
                    entry.put(FIELD_TYPE, "s")
                    entry.put(FIELD_VALUE, value)
                }
                else -> return@forEach
            }
            entries.put(entry)
        }
        root.put(FIELD_ENTRIES, entries)
        return root.toString(2)
    }

    /**
     * JSON 을 DataStore 에 되돌립니다.
     *
     * @return 적용한 항목 수. 형식이 다르거나 파싱에 실패하면 null —
     *   호출자가 "읽을 수 없는 백업 파일" 안내를 띄웁니다.
     *   항목별 파싱 오류는 건너뛰므로 일부가 손상돼도 나머지는 복원됩니다.
     */
    suspend fun importFromJson(dataStore: DataStore<Preferences>, json: String): Int? {
        val root = try {
            JSONObject(json)
        } catch (_: Exception) {
            return null
        }
        if (root.optInt(FIELD_FORMAT, -1) != FORMAT_VERSION) return null
        val entries = root.optJSONArray(FIELD_ENTRIES) ?: return null

        var applied = 0
        dataStore.edit { prefs ->
            for (i in 0 until entries.length()) {
                val entry = entries.optJSONObject(i) ?: continue
                val name = entry.optString(FIELD_KEY)
                if (name.isEmpty()) continue
                try {
                    when (entry.optString(FIELD_TYPE)) {
                        "b" -> prefs[booleanPreferencesKey(name)] = entry.getBoolean(FIELD_VALUE)
                        "i" -> prefs[intPreferencesKey(name)] = entry.getInt(FIELD_VALUE)
                        "l" -> prefs[longPreferencesKey(name)] = entry.getLong(FIELD_VALUE)
                        "f" -> prefs[floatPreferencesKey(name)] =
                            entry.getDouble(FIELD_VALUE).toFloat()
                        "s" -> prefs[stringPreferencesKey(name)] = entry.getString(FIELD_VALUE)
                        else -> continue
                    }
                    applied++
                } catch (_: Exception) {
                    // 손상된 한 항목 때문에 전체 복원이 실패하지 않도록 건너뜁니다.
                }
            }
        }
        return applied
    }
}
