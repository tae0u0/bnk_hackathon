/* ── 대시보드 ── */
async function loadDashboard() {
  await loadAccounts();
  const total = accounts.reduce((s, a) => s + Number(a.balance), 0);
  document.getElementById('summary-cards').innerHTML = `
    <div class="summary-card">
      <div class="summary-label">총 자산</div>
      <div class="summary-value">${fmt(total)}</div>
      <div class="summary-sub">계좌 ${accounts.length}개</div>
    </div>
    ${accounts.map(a => `
    <div class="summary-card" style="background:var(--navy-light)">
      <div class="summary-label">${a.type === '입출금' ? '입출금' : '저축'}</div>
      <div class="summary-value" style="font-size:18px">${fmt(a.balance)}</div>
      <div class="summary-sub">${a.accountNumber}</div>
    </div>`).join('')}`;

  const now = new Date();
  const year = now.getFullYear(), month = String(now.getMonth() + 1).padStart(2, '0');
  let txHtml = '<div class="empty">거래내역이 없습니다.</div>';
  if (accounts.length) {
    const r = await api('GET', `/transactions?accountNumber=${accounts[0].accountNumber}&from=${year}-${month}-01&to=${year}-${month}-31`);
    if (r.ok && r.json && r.json.length) txHtml = buildTxTable(r.json.slice(-5).reverse());
  }
  document.getElementById('recent-transactions').innerHTML = txHtml;

  let summaryHtml = '<div class="empty">데이터 없음</div>';
  const sr = await api('GET', `/stats/summary?year=${year}&month=${now.getMonth() + 1}`);
  if (sr.ok && sr.json) {
    const s = sr.json;
    summaryHtml = `
      <div class="rate-list">
        <div class="rate-item"><div class="rate-currency">총 입금</div><div class="rate-value" style="color:var(--green)">${fmt(s.totalIncome || 0)}</div></div>
        <div class="rate-item"><div class="rate-currency">총 출금</div><div class="rate-value" style="color:var(--red)">${fmt(s.totalExpense || 0)}</div></div>
        <div class="rate-item"><div class="rate-currency">이체</div><div class="rate-value">${fmt(s.totalTransfer || 0)}</div></div>
        <div class="rate-item"><div class="rate-currency">순 증감</div><div class="rate-value">${fmt((s.totalIncome || 0) - (s.totalExpense || 0))}</div></div>
      </div>`;
  }
  document.getElementById('monthly-summary').innerHTML = summaryHtml;
}

/* ── 이체 ── */
async function doTransfer() {
  const fromAccount = document.getElementById('transfer-from').value;
  const toAccount   = document.getElementById('transfer-to').value.trim();
  const amount      = document.getElementById('transfer-amount').value;
  const memo        = document.getElementById('transfer-memo').value.trim();
  const msg         = document.getElementById('transfer-msg');
  const r = await api('POST', '/transfer', { fromAccount, toAccount, amount, memo });
  if (r.ok) {
    msg.className = 'msg ok';
    msg.textContent = '이체가 완료되었습니다.';
    document.getElementById('transfer-to').value = '';
    document.getElementById('transfer-amount').value = '';
    document.getElementById('transfer-memo').value = '';
    await loadAccounts();
    populateAccountSelects(['transfer-from']);
  } else { msg.className = 'msg err'; msg.textContent = r.text; }
}

/* ── 거래내역 ── */
async function setupTransactions() {
  populateAccountSelects(['tx-account']);
  await loadTransactions();
}

async function loadTransactions() {
  const accountNumber = document.getElementById('tx-account').value;
  if (!accountNumber) { document.getElementById('tx-list').innerHTML = '<div class="empty">계좌를 선택하세요.</div>'; return; }
  const type = document.getElementById('tx-type').value;
  const from = document.getElementById('tx-from').value;
  const to   = document.getElementById('tx-to').value;
  let url = `/transactions?accountNumber=${accountNumber}`;
  if (type) url += `&type=${type}`;
  if (from) url += `&from=${from}`;
  if (to)   url += `&to=${to}`;
  const r  = await api('GET', url);
  const el = document.getElementById('tx-list');
  if (!r.ok || !r.json || !r.json.length) { el.innerHTML = '<div class="empty">거래내역이 없습니다.</div>'; return; }
  el.innerHTML = `<div class="card"><div class="table-wrap">${buildTxTable(r.json.reverse())}</div></div>`;
}

function buildTxTable(rows) {
  const typeLabel = { DEPOSIT: '입금', WITHDRAWAL: '출금', TRANSFER_IN: '이체입금', TRANSFER_OUT: '이체출금', EXCHANGE: '환전', SAVINGS_DEPOSIT: '적금납입', LOAN_RECEIVE: '대출실행', LOAN_REPAY: '대출상환' };
  const typeBadge = { DEPOSIT: 'badge-green', WITHDRAWAL: 'badge-red', TRANSFER_IN: 'badge-green', TRANSFER_OUT: 'badge-red', EXCHANGE: 'badge-blue', SAVINGS_DEPOSIT: 'badge-yellow', LOAN_RECEIVE: 'badge-blue', LOAN_REPAY: 'badge-gray' };
  return `<table>
    <tr><th>유형</th><th>금액</th><th>잔액</th><th>메모</th><th>일시</th></tr>
    ${rows.map(t => {
      const isIn = ['DEPOSIT', 'TRANSFER_IN', 'LOAN_RECEIVE'].includes(t.type);
      return `<tr>
        <td><span class="badge ${typeBadge[t.type] || 'badge-gray'}">${typeLabel[t.type] || t.type}</span></td>
        <td class="${isIn ? 'amount-in' : 'amount-out'}">${isIn ? '+' : '-'}${fmt(t.amount)}</td>
        <td>${fmt(t.balanceAfter)}</td>
        <td>${t.memo || '-'}</td>
        <td>${fmtDate(t.timestamp)}</td>
      </tr>`;
    }).join('')}
  </table>`;
}
