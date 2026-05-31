/* ── 전역 상태 ── */
const API = 'http://127.0.0.1:8080';
let token        = localStorage.getItem('token') || null;
let currentUser  = null;
let accounts     = [];
let chatRoom     = 'general';
let chatSSE      = null;
let alertSSE     = null;
let unreadAlerts = 0;

/* ── HTTP ── */
function authHeader() { return token ? { Authorization: token } : {}; }

async function api(method, path, body) {
  const opts = { method, headers: { ...authHeader() } };
  if (body && method !== 'GET') {
    opts.headers['Content-Type'] = 'application/x-www-form-urlencoded';
    opts.body = new URLSearchParams(body).toString();
  }
  const res  = await fetch(API + path, opts);
  const text = await res.text();
  let json;
  try { json = JSON.parse(text); } catch { json = null; }
  return { ok: res.ok, status: res.status, text, json };
}

/* ── 포맷 ── */
function fmt(n)      { return Number(n).toLocaleString('ko-KR') + '원'; }
function fmtDate(ts) { return ts ? new Date(Number(ts)).toLocaleString('ko-KR') : '-'; }

/* ── 토스트 ── */
function toast(msg, type = '') {
  const t = document.getElementById('toast');
  t.textContent = msg;
  t.className = 'toast' + (type ? ' ' + type : '');
  t.classList.remove('hidden');
  clearTimeout(t._timer);
  t._timer = setTimeout(() => t.classList.add('hidden'), 3000);
}

/* ── 모달 ── */
function openModal(id) { document.getElementById(id).classList.remove('hidden'); }
function closeModal(id) { document.getElementById(id).classList.add('hidden'); }

document.querySelectorAll('.modal').forEach(m => {
  m.addEventListener('click', e => { if (e.target === m) m.classList.add('hidden'); });
});
