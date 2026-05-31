/* ── 적금 ── */
async function loadSavingsProducts() {
  const r  = await api('GET', '/savings/products');
  const el = document.getElementById('savings-products');
  if (!r.ok || !r.json) { el.innerHTML = '<div class="empty">상품 없음</div>'; return; }
  el.innerHTML = `<div class="product-cards">${r.json.map(p => `
    <div class="product-card">
      <div class="product-name">${p.name}</div>
      <div class="product-rate">${p.annualRate}%</div>
      <div class="product-detail">기간: ${p.months}개월</div>
      <div class="product-detail">최소 납입: ${fmt(p.minMonthly)}</div>
      <div class="product-detail" style="margin-top:8px">${p.description || ''}</div>
      <button class="btn-primary full" style="margin-top:14px" onclick="openJoinSavings(${p.id})">가입하기</button>
    </div>`).join('')}</div>`;
}

function openJoinSavings(productId) {
  document.getElementById('sj-product-id').value = productId;
  populateAccountSelects(['sj-account']);
  openModal('savings-join-modal');
}

async function doJoinSavings() {
  const productId     = document.getElementById('sj-product-id').value;
  const accountNumber = document.getElementById('sj-account').value;
  const monthlyAmount = document.getElementById('sj-monthly').value;
  const r = await api('POST', '/savings/join', { productId, accountNumber, monthlyAmount });
  if (r.ok) { toast('적금 가입 완료!', 'success'); closeModal('savings-join-modal'); }
  else { toast(r.text, 'error'); }
}

async function loadMySavings() {
  const r  = await api('GET', '/savings/my');
  const el = document.getElementById('savings-my');
  if (!r.ok || !r.json || !r.json.length) { el.innerHTML = '<div class="empty">가입한 적금이 없습니다.</div>'; return; }
  el.innerHTML = r.json.map(s => `
    <div class="savings-item">
      <div class="item-header">
        <div class="item-title">${s.productName || '적금상품'}</div>
        <span class="badge ${s.status === 'ACTIVE' ? 'badge-green' : 'badge-gray'}">${s.status === 'ACTIVE' ? '운용중' : '해지'}</span>
      </div>
      <div class="item-details">
        <div class="item-detail-row"><div class="detail-label">납입액</div><div class="detail-value">${fmt(s.totalDeposited)}</div></div>
        <div class="item-detail-row"><div class="detail-label">월납입</div><div class="detail-value">${fmt(s.monthlyAmount)}</div></div>
        <div class="item-detail-row"><div class="detail-label">금리</div><div class="detail-value">${s.annualRate}%</div></div>
        <div class="item-detail-row"><div class="detail-label">만기</div><div class="detail-value">${fmtDate(s.maturityDate)}</div></div>
      </div>
      ${s.status === 'ACTIVE' ? `<div class="item-actions">
        <button class="btn-ghost" onclick="openSavingsDeposit(${s.id})">납입</button>
        <button class="btn-ghost" style="color:var(--red);border-color:var(--red)" onclick="closeSavings(${s.id})">해지</button>
      </div>` : ''}
    </div>`).join('');
}

function showSavingTab(name, btn) {
  document.querySelectorAll('.saving-tab').forEach(t => { t.classList.remove('active'); t.classList.add('hidden'); });
  document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
  document.getElementById('savings-' + name).classList.remove('hidden');
  document.getElementById('savings-' + name).classList.add('active');
  btn.classList.add('active');
  if (name === 'my') loadMySavings();
}

function openSavingsDeposit(savingsId) {
  document.getElementById('sd-savings-id').value = savingsId;
  document.getElementById('sd-amount').value = '';
  populateAccountSelects(['sd-account']);
  openModal('savings-deposit-modal');
}

async function doSavingsDeposit() {
  const savingsId     = document.getElementById('sd-savings-id').value;
  const accountNumber = document.getElementById('sd-account').value;
  const amount        = document.getElementById('sd-amount').value;
  const r = await api('POST', '/savings/deposit', { savingsId, accountNumber, amount });
  if (r.ok) { toast('납입 완료', 'success'); closeModal('savings-deposit-modal'); loadMySavings(); }
  else { toast(r.text, 'error'); }
}

async function closeSavings(savingsId) {
  if (!confirm('적금을 해지하시겠습니까? 조기 해지 시 이자가 감소합니다.')) return;
  const accountNumber = accounts[0]?.accountNumber;
  if (!accountNumber) { toast('계좌가 없습니다.', 'error'); return; }
  const r = await api('POST', '/savings/close', { savingsId, accountNumber });
  if (r.ok) { toast('적금 해지 완료', 'success'); await loadMySavings(); await loadAccounts(); }
  else { toast(r.text, 'error'); }
}
