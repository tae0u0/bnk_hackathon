/* ── 알림 ── */
function startAlertSse() {
  if (alertSSE) { alertSSE.close(); }
  alertSSE = new EventSource(`${API}/alert/stream?token=${token}`);
  alertSSE.onmessage = e => {
    try {
      const a = JSON.parse(e.data);
      unreadAlerts++;
      updateAlertBadge();
      toast(`[${a.alertType}] ${a.message}`);
    } catch {}
  };
}

function updateAlertBadge() {
  const badge = document.getElementById('alert-badge');
  if (unreadAlerts > 0) {
    badge.textContent = unreadAlerts;
    badge.classList.remove('hidden');
  } else {
    badge.classList.add('hidden');
  }
}

async function loadAlerts() {
  const r  = await api('GET', '/alert/list');
  const el = document.getElementById('alert-list');
  if (!r.ok || !r.json || !r.json.length) { el.innerHTML = '<div class="empty">알림이 없습니다.</div>'; return; }
  const typeLabel = { DEPOSIT: '입금', WITHDRAW: '출금', TRANSFER: '이체', EXCHANGE: '환전', LOAN: '대출', SAVINGS: '적금' };
  el.innerHTML = r.json.reverse().map(a => `
    <div class="alert-item ${a.read ? '' : 'unread'}" onclick="readAlert(${a.id}, this)">
      <div class="alert-dot ${a.read ? 'read' : ''}"></div>
      <div>
        <div class="alert-type">${typeLabel[a.alertType] || a.alertType}</div>
        <div class="alert-text">${a.message}</div>
        <div class="alert-time">${fmtDate(a.timestamp)}</div>
      </div>
    </div>`).join('');
  unreadAlerts = r.json.filter(a => !a.read).length;
  updateAlertBadge();
}

async function readAlert(id, itemEl) {
  const r = await api('POST', '/alert/read', { id });
  if (r.ok) {
    itemEl.classList.remove('unread');
    itemEl.querySelector('.alert-dot').classList.add('read');
    if (unreadAlerts > 0) { unreadAlerts--; updateAlertBadge(); }
  }
}

async function markAllRead() {
  const r = await api('POST', '/alert/read', { id: 'all' });
  if (r.ok) { unreadAlerts = 0; updateAlertBadge(); await loadAlerts(); }
}
