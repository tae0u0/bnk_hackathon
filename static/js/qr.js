/* ── QR ── */
async function generateQr() {
  const accountNumber = document.getElementById('qr-account').value;
  const amount        = document.getElementById('qr-amount').value;
  const memo          = document.getElementById('qr-memo').value.trim();
  if (!accountNumber || !amount) { toast('계좌와 금액을 입력하세요.', 'error'); return; }
  const r  = await api('POST', '/qr/generate', { accountNumber, amount, memo });
  const el = document.getElementById('qr-result');
  if (r.ok && r.json) {
    const d = r.json;
    el.innerHTML = `
      <div class="qr-code-text">${d.code}</div>
      <div class="qr-detail">금액: ${fmt(d.amount)}</div>
      ${d.memo ? `<div class="qr-detail">메모: ${d.memo}</div>` : ''}
      <div class="qr-detail">만료: ${fmtDate(d.expiredAt)}</div>`;
  } else { el.innerHTML = `<div class="empty">${r.text}</div>`; }
}

async function lookupQr() {
  const code = document.getElementById('qr-pay-code').value.trim();
  if (!code) return;
  const r  = await api('GET', `/qr?code=${code}`);
  const el = document.getElementById('qr-info');
  if (r.ok && r.json) {
    const d = r.json;
    el.classList.add('visible');
    el.innerHTML = `
      <div class="qr-info-row"><span class="qr-info-label">받는 분</span><span class="qr-info-value">${d.receiverName}</span></div>
      <div class="qr-info-row"><span class="qr-info-label">금액</span><span class="qr-info-value">${fmt(d.amount)}</span></div>
      ${d.memo ? `<div class="qr-info-row"><span class="qr-info-label">메모</span><span class="qr-info-value">${d.memo}</span></div>` : ''}`;
  } else { el.classList.remove('visible'); toast(r.text, 'error'); }
}

async function payQr() {
  const code        = document.getElementById('qr-pay-code').value.trim();
  const fromAccount = document.getElementById('qr-pay-account').value;
  const msg         = document.getElementById('qr-pay-msg');
  const r = await api('POST', '/qr/pay', { code, fromAccount });
  if (r.ok && r.json) {
    msg.className = 'msg ok';
    msg.textContent = `결제 완료: ${fmt(r.json.amount)} (잔액: ${fmt(r.json.fromBalance)})`;
    document.getElementById('qr-pay-code').value = '';
    document.getElementById('qr-info').classList.remove('visible');
    await loadAccounts();
    populateAccountSelects(['qr-pay-account']);
  } else { msg.className = 'msg err'; msg.textContent = r.text; }
}
