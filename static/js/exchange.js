/* ── 환율 ── */
async function loadExchangeRates() {
  const r  = await api('GET', '/exchange/rates');
  const el = document.getElementById('exchange-rates');
  if (!r.ok || !r.json) { el.innerHTML = '<div class="empty">환율 정보 없음</div>'; return; }
  const currencies = { USD: '달러', JPY: '엔', EUR: '유로', CNY: '위안' };
  el.innerHTML = `<div class="rate-list">${Object.entries(r.json).map(([code, rate]) => `
    <div class="rate-item">
      <div class="rate-currency">${code} (${currencies[code] || ''})</div>
      <div class="rate-value">${Number(rate).toLocaleString()}원</div>
      <div class="rate-sub">1 ${code} = ${Number(rate).toLocaleString()}원</div>
    </div>`).join('')}</div>`;
}

async function calcExchange() {
  const from   = document.getElementById('ex-from').value;
  const to     = document.getElementById('ex-to').value;
  const amount = document.getElementById('ex-amount').value;
  if (!amount) { toast('금액을 입력하세요.', 'error'); return; }
  const r  = await api('GET', `/exchange/convert?from=${from}&to=${to}&amount=${amount}`);
  const el = document.getElementById('ex-result');
  if (!r.ok || !r.json) { el.innerHTML = r.text; return; }
  const d = r.json;
  el.innerHTML = `
    <div class="ex-row"><span>입력</span><span>${Number(d.inputAmount).toLocaleString()} ${from}</span></div>
    <div class="ex-row"><span>환전금액</span><span>${Number(d.convertedAmount).toLocaleString()} ${to}</span></div>
    <div class="ex-row"><span>수수료 (1.5%)</span><span>-${Number(d.fee).toLocaleString()} ${to}</span></div>
    <div class="ex-row ex-total"><span>최종 수령</span><span>${Number(d.netAmount).toLocaleString()} ${to}</span></div>`;
}

async function executeExchange() {
  const from          = document.getElementById('ex-from').value;
  const to            = document.getElementById('ex-to').value;
  const amount        = document.getElementById('ex-amount').value;
  const accountNumber = document.getElementById('ex-account').value;
  const msg           = document.getElementById('ex-msg');
  const r = await api('POST', '/exchange/execute', { from, to, amount, accountNumber });
  if (r.ok && r.json) {
    msg.className = 'msg ok';
    msg.textContent = `환전 완료: ${Number(r.json.netAmount).toLocaleString()} ${to} (수수료: ${Number(r.json.fee).toLocaleString()})`;
    await loadAccounts();
    populateAccountSelects(['ex-account']);
  } else { msg.className = 'msg err'; msg.textContent = r.text; }
}
