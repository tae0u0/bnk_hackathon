/* ── 계좌 ── */
async function loadAccounts() {
  const r = await api('GET', '/account/list');
  accounts = r.json || [];
}

function populateAccountSelects(ids) {
  ids.forEach(id => {
    const sel = document.getElementById(id);
    if (!sel) return;
    sel.innerHTML = accounts.map(a =>
      `<option value="${a.accountNumber}">${a.accountNumber} (${fmt(a.balance)})</option>`
    ).join('');
  });
}

async function createAccount() {
  const type = document.getElementById('account-type').value;
  const r = await api('POST', '/account/create', { type });
  if (r.ok) {
    toast('계좌가 개설되었습니다.', 'success');
    await loadAccounts();
    await loadAccountList();
  } else { toast(r.text, 'error'); }
}

async function loadAccountList() {
  await loadAccounts();
  const el = document.getElementById('account-list');
  if (!accounts.length) { el.innerHTML = '<div class="empty">계좌가 없습니다.</div>'; return; }
  el.innerHTML = `<div class="account-cards">${accounts.map(a => `
    <div class="account-card">
      <div class="acc-type">${a.type === '입출금' ? '입출금통장' : '저축통장'}</div>
      <div class="acc-num">${a.accountNumber}</div>
      <div class="acc-balance">${fmt(a.balance)}</div>
      <div class="acc-actions">
        <button class="acc-btn" onclick="openDeposit('${a.accountNumber}')">입금</button>
        <button class="acc-btn" onclick="openWithdraw('${a.accountNumber}')">출금</button>
      </div>
    </div>`).join('')}</div>`;
}

function openDeposit(num) {
  document.getElementById('dep-account').value = num;
  document.getElementById('dep-amount').value = '';
  openModal('deposit-modal');
}

function openWithdraw(num) {
  document.getElementById('wd-account').value = num;
  document.getElementById('wd-amount').value = '';
  openModal('withdraw-modal');
}

async function doDeposit() {
  const accountNumber = document.getElementById('dep-account').value;
  const amount        = document.getElementById('dep-amount').value;
  const r = await api('POST', '/account/deposit', { accountNumber, amount });
  if (r.ok) { toast('입금 완료', 'success'); closeModal('deposit-modal'); await loadAccountList(); }
  else { toast(r.text, 'error'); }
}

async function doWithdraw() {
  const accountNumber = document.getElementById('wd-account').value;
  const amount        = document.getElementById('wd-amount').value;
  const r = await api('POST', '/account/withdraw', { accountNumber, amount });
  if (r.ok) { toast('출금 완료', 'success'); closeModal('withdraw-modal'); await loadAccountList(); }
  else { toast(r.text, 'error'); }
}
