/**
 * ChargeSound 관리자 백엔드 — Google Apps Script + 스프레드시트.
 *
 * 배포 방법은 tools/admin-backend/README.md 를 참고하세요.
 *
 * 하는 일
 *  - register : 기기 등록/갱신 (모델·OS·앱 버전·충전 세션 등) + 선물/공지 회신
 *  - poll     : 선물/공지 확인 (등록과 동일한 회신)
 *  - adminList: 관리자용 사용자 전체 목록 (토큰 필요)
 *  - grant    : 선물 지급 — adfree(기간) / permanent(영구 광고 없음+프리미엄)
 *  - revoke   : 선물 회수 (기기에 kind='revoked' 로 한 번 전달 후 종료)
 *  - notice   : 공지 보내기 (전체 또는 특정 기기)
 *
 * 보안
 *  - adminList/grant/revoke/notice 는 ADMIN_TOKEN 이 맞아야 합니다.
 *  - 앱에토큰이 포함되므로 APK를 뜯으면 노출됩니다 — 개인용 규모의
 *    방어선으로만 생각하고, 시트 수동 정리도 가능하게 해 두었습니다.
 */

// ── 설정 ──
var ADMIN_TOKEN = 'chargesound-admin-2026';
/**
 * 스프레드시트 ID — 시트 URL 의 /d/ 와 /edit 사이 문자열.
 *
 * 시트 안의 "확장 프로그램 → Apps Script"로 열면(컨테이너 바인딩)
 * 비워 두어도 됩니다. script.google.com 에서 별도 스크립트로 만들면
 * 반드시 이 ID 를 붙여넣어야 합니다.
 */
var SPREADSHEET_ID = '';
var SHEET_DEVICES = 'devices';
var SHEET_GIFTS = 'gifts';
var SHEET_NOTICES = 'notices';

var DEVICE_HEADERS = [
  'deviceId', 'firstSeen', 'lastSeen', 'model', 'manufacturer', 'sdk', 'os',
  'appVersion', 'locale', 'sessions', 'premium', 'adFreeMinutes',
  'giftKind', 'giftUntil', 'giftAt'
];
var GIFT_HEADERS = ['time', 'deviceId', 'action', 'kind', 'until', 'note'];
var NOTICE_HEADERS = ['time', 'id', 'target', 'text'];

function doPost(e) {
  var body;
  try {
    body = JSON.parse(e.postContents);
  } catch (err) {
    return json({ ok: false, error: 'bad json' });
  }
  try {
    return json(handle(body));
  } catch (err) {
    return json({ ok: false, error: String(err) });
  }
}

/** 브라우저에서 직접 테스트할 때 사용합니다. */
function doGet(e) {
  var body = {};
  var p = e && e.parameter ? e.parameter : {};
  for (var k in p) body[k] = p[k];
  if (body.action === 'adminList') body.token = p.token;
  try {
    return json(handle(body));
  } catch (err) {
    return json({ ok: false, error: String(err) });
  }
}

function handle(body) {
  var action = body.action;
  if (action === 'register') return registerDevice(body);
  if (action === 'poll') return pollDevice(body);
  if (action === 'adminList') {
    requireToken(body);
    return adminList();
  }
  if (action === 'grant') {
    requireToken(body);
    return grantGift(body);
  }
  if (action === 'grantAll') {
    requireToken(body);
    return grantAll(body);
  }
  if (action === 'revoke') {
    requireToken(body);
    return revokeGift(body);
  }
  if (action === 'revokeAll') {
    requireToken(body);
    return revokeAll(body);
  }
  if (action === 'notice') {
    requireToken(body);
    return sendNotice(body);
  }
  return { ok: false, error: 'unknown action' };
}

function requireToken(body) {
  if (body.token !== ADMIN_TOKEN) throw 'forbidden';
}

// ── 기기 등록 / 폴링 ──

function registerDevice(body) {
  var id = String(body.deviceId || '');
  if (id.length < 8) return { ok: false, error: 'bad deviceId' };

  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var row = findRow_(sheet, id, 0);
  var now = nowStr_();
  var isFirst = row < 0;
  if (isFirst) {
    sheet.appendRow([
      id, now, now,
      str_(body.model), str_(body.manufacturer), num_(body.sdk), str_(body.os),
      str_(body.appVersion), str_(body.locale), num_(body.sessions),
      bool_(body.premium), num_(body.adFreeMinutes),
      '', 0, 0
    ]);
    row = sheet.getLastRow();
  } else {
    var firstSeen = sheet.getRange(row, 2).getValue();
    sheet.getRange(row, 2).setValue(firstSeen); // 첫 등록 시각 유지
    sheet.getRange(row, 3).setValue(now);
    sheet.getRange(row, 4).setValue(str_(body.model));
    sheet.getRange(row, 5).setValue(str_(body.manufacturer));
    sheet.getRange(row, 6).setValue(num_(body.sdk));
    sheet.getRange(row, 7).setValue(str_(body.os));
    sheet.getRange(row, 8).setValue(str_(body.appVersion));
    sheet.getRange(row, 9).setValue(str_(body.locale));
    sheet.getRange(row, 10).setValue(num_(body.sessions));
    sheet.getRange(row, 11).setValue(bool_(body.premium));
    sheet.getRange(row, 12).setValue(num_(body.adFreeMinutes));
  }
  return syncReply_(sheet, row, body);
}

function pollDevice(body) {
  var id = String(body.deviceId || '');
  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var row = findRow_(sheet, id, 0);
  if (row < 0) return { ok: true, gift: null, notice: null };
  sheet.getRange(row, 3).setValue(nowStr_());
  return syncReply_(sheet, row, body);
}

/** 등록/폴링 공통 회신 — 기기에 아직 모르는 선물/공지만 돌려줍니다. */
function syncReply_(sheet, row, body) {
  var ackGiftAt = num_(body.ackGiftAt);
  var ackNoticeId = str_(body.ackNoticeId);

  var giftKind = str_(sheet.getRange(row, 13).getValue());
  var giftUntil = num_(sheet.getRange(row, 14).getValue());
  var giftAt = num_(sheet.getRange(row, 15).getValue());
  var gift = null;
  if (giftKind !== '' && giftAt > ackGiftAt) {
    gift = { kind: giftKind, until: giftUntil, at: giftAt };
  }

  var notice = latestNotice_(str_(body.deviceId), ackNoticeId);
  return { ok: true, gift: gift, notice: notice };
}

function latestNotice_(deviceId, ackId) {
  var sheet = getSheet_(SHEET_NOTICES, NOTICE_HEADERS);
  var last = sheet.getLastRow();
  for (var r = last; r >= 2; r--) {
    var target = str_(sheet.getRange(r, 3).getValue());
    if (target !== 'all' && target !== deviceId) continue;
    var id = str_(sheet.getRange(r, 2).getValue());
    if (id !== '' && id !== ackId) {
      return { id: id, text: str_(sheet.getRange(r, 4).getValue()) };
    }
  }
  return null;
}

// ── 관리자 액션 ──

function adminList() {
  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var last = sheet.getLastRow();
  var devices = [];
  for (var r = 2; r <= last; r++) {
    var v = sheet.getRange(r, 1, 1, DEVICE_HEADERS.length).getValues()[0];
    if (!str_(v[0])) continue;
    devices.push({
      deviceId: str_(v[0]),
      firstSeen: fmtDate_(v[1]),
      lastSeen: fmtDate_(v[2]),
      model: str_(v[3]),
      manufacturer: str_(v[4]),
      sdk: num_(v[5]),
      os: str_(v[6]),
      appVersion: str_(v[7]),
      locale: str_(v[8]),
      sessions: num_(v[9]),
      premium: v[10] === true || v[10] === 'TRUE',
      adFreeMinutes: num_(v[11]),
      giftKind: str_(v[12]),
      giftUntil: num_(v[13]),
      giftAt: num_(v[14])
    });
  }
  // 최근 접속 순 정렬 (문자열이라 ISO 형태라 사전순과 동일)
  devices.sort(function (a, b) { return a.lastSeen < b.lastSeen ? 1 : -1; });
  return { ok: true, total: devices.length, devices: devices };
}

// 선물 종류 — 앱의 SettingsRepository.applyAdminGift 와 같은 집합이어야 합니다.
//   adfree   : 기간제 광고 없는 시간 (until = 만료 epoch ms)
//   permanent: 영구 광고 없음 + 프리미엄 (until = 0)
//   premium  : 프리미엄 콘텐츠만 해금 (until = 0)
//   trial    : 프리미엄 체험 — 기간만료 시 앱이 자동 해제 (until = 만료 epoch ms)
//   pro      : 프로 기능 팩 해금 (until = 0)
//              어떤 ID 가 열리는지는 앱이 PremiumCatalog.allProFeatureIds() 로
//              그때그때 계산하므로, 서버는 kind 만 알면 됩니다. 앱에 프로
//              기능을 추가해도 재지급할 필요가 없습니다.
//   credits  : 무료 잠금 해제 크레딧 (until = 개수)
function validKind_(kind) {
  return kind === 'adfree' || kind === 'permanent' ||
    kind === 'premium' || kind === 'trial' || kind === 'pro' ||
    kind === 'credits';
}

/** 기기 행 한 줄에 선물을 기록합니다. */
function applyGiftRow_(sheet, row, kind, until) {
  // until 을 값으로 저장하는 종류: 기간제(만료 시각) · 체험(만료 시각) · 크레딧(개수)
  var value = (kind === 'adfree' || kind === 'trial' || kind === 'credits')
    ? num_(until) : 0;
  sheet.getRange(row, 13).setValue(kind);
  sheet.getRange(row, 14).setValue(value);
  sheet.getRange(row, 15).setValue(Date.now());
}

function grantGift(body) {
  var id = String(body.deviceId || '');
  var kind = String(body.kind || '');
  if (!validKind_(kind)) return { ok: false, error: 'bad kind' };

  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var row = findRow_(sheet, id, 0);
  if (row < 0) return { ok: false, error: 'no device' };

  applyGiftRow_(sheet, row, kind, body.until);
  logGift_(id, 'grant', kind, num_(body.until));
  return { ok: true };
}

/** 전체 사용자에게 일괄 지급 — 목록이 비어도 ok 를 돌려줍니다. */
function grantAll(body) {
  var kind = String(body.kind || '');
  if (!validKind_(kind)) return { ok: false, error: 'bad kind' };

  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var last = sheet.getLastRow();
  var count = 0;
  for (var r = 2; r <= last; r++) {
    if (!str_(sheet.getRange(r, 1).getValue())) continue;
    applyGiftRow_(sheet, r, kind, body.until);
    count++;
  }
  logGift_('ALL', 'grantAll', kind, num_(body.until));
  return { ok: true, count: count };
}

function revokeGift(body) {
  var id = String(body.deviceId || '');
  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var row = findRow_(sheet, id, 0);
  if (row < 0) return { ok: false, error: 'no device' };

  // 'revoked' 를 giftAt 갱신과 함께 한 번 전달하면 기기가 선물을 정리합니다.
  sheet.getRange(row, 13).setValue('revoked');
  sheet.getRange(row, 14).setValue(0);
  sheet.getRange(row, 15).setValue(Date.now());

  logGift_(id, 'revoke', '', 0);
  return { ok: true };
}

/** 전체 사용자 선물 일괄 회수. */
function revokeAll(body) {
  var sheet = getSheet_(SHEET_DEVICES, DEVICE_HEADERS);
  var last = sheet.getLastRow();
  var count = 0;
  for (var r = 2; r <= last; r++) {
    if (!str_(sheet.getRange(r, 1).getValue())) continue;
    sheet.getRange(r, 13).setValue('revoked');
    sheet.getRange(r, 14).setValue(0);
    sheet.getRange(r, 15).setValue(Date.now());
    count++;
  }
  logGift_('ALL', 'revokeAll', '', 0);
  return { ok: true, count: count };
}

function sendNotice(body) {
  var target = str_(body.target) || 'all';
  var text = str_(body.text);
  if (text === '') return { ok: false, error: 'empty text' };
  var id = 'n' + Date.now();
  var sheet = getSheet_(SHEET_NOTICES, NOTICE_HEADERS);
  sheet.appendRow([nowStr_(), id, target, text]);
  return { ok: true, id: id };
}

function logGift_(deviceId, action, kind, until) {
  var sheet = getSheet_(SHEET_GIFTS, GIFT_HEADERS);
  sheet.appendRow([nowStr_(), deviceId, action, kind, until, '']);
}

// ── 유틸 ──

function json(obj) {
  return ContentService
    .createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

/**
 * 시트를 찾습니다.
 * - 시트 안에서 연 스크립트(컨테이너 바인딩)면 현재 문서를 사용합니다.
 * - script.google.com 에서 만든 스크립트면 SPREADSHEET_ID 를 사용합니다.
 */
function getSpreadsheet_() {
  var ss = SpreadsheetApp.getActiveSpreadsheet();
  if (ss) return ss;
  if (SPREADSHEET_ID) return SpreadsheetApp.openById(SPREADSHEET_ID);
  throw 'SPREADSHEET_ID 를 설정하세요 (Code.gs 맨 위)';
}

function getSheet_(name, headers) {
  var ss = getSpreadsheet_();
  var sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
    sheet.appendRow(headers);
    sheet.getRange(1, 1, 1, headers.length).setFontWeight('bold');
  }
  return sheet;
}

function findRow_(sheet, value, column) {
  var last = sheet.getLastRow();
  if (last < 2) return -1;
  var values = sheet.getRange(2, column + 1, last - 1, 1).getValues();
  for (var i = 0; i < values.length; i++) {
    if (String(values[i][0]) === String(value)) return i + 2;
  }
  return -1;
}

function nowStr_() {
  return Utilities.formatDate(new Date(), Session.getScriptTimeZone(), 'yyyy-MM-dd HH:mm');
}

function str_(v) { return v === null || v === undefined ? '' : String(v); }

/** 시트가 날짜 문자열을 Date 로 자동 변환해 둔 경우 다시 'yyyy-MM-dd HH:mm' 형태로. */
function fmtDate_(v) {
  if (v instanceof Date) {
    return Utilities.formatDate(v, Session.getScriptTimeZone(), 'yyyy-MM-dd HH:mm');
  }
  return str_(v);
}
function num_(v) {
  var n = Number(v);
  return isFinite(n) ? n : 0;
}
function bool_(v) { return v === true || v === 'true' || v === 'TRUE'; }
