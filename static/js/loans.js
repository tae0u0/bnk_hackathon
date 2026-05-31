/* ── 대출 ── */
async function loadLoanProducts() {
  const r  = await api('GET', '/loan/products');
  const el = document.getElementById('loan-products');
  if (!r.ok || !r.json) { el.innerHTML = '<div class="empty">상품 없음</div>'; return; }
  el.innerHTML = `<div class="product-cards">${r.json.map(p => `
    <div class="product-card">
      <div class="product-name">${p.name}</div>
      <div class="product-rate">${p.annualRate}%</div>
      <div class="product-detail">최대: ${fmt(p.maxAmount)}</div>
      <div class="product-detail">기간: ${p.months}개월</div>
      <button class="btn-primary full" style="margin-top:14px" onclick="openApplyLoan(${p.id})">신청하기</button>
    </div>`).join('')}</div>`;
}

function showLoanTab(name, btn) {
  document.querySelectorAll('.loan-tab').forEach(t => { t.classList.remove('active'); t.classList.add('hidden'); });
  document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
  document.getElementById('loan-' + name).classList.remove('hidden');
  document.getElementById('loan-' + name).classList.add('active');
  btn.classList.add('active');
  if (name === 'my') loadMyLoans();
}

function openApplyLoan(productId) {
  document.getElementById('la-product-id').value = productId;
  document.getElementById('la-amount').value = '';
  populateAccountSelects(['la-account']);
  openModal('loan-apply-modal');
}

async function doApplyLoan() {
  const productId     = document.getElementById('la-product-id').value;
  const accountNumber = document.getElementById('la-account').value;
  const amount        = document.getElementById('la-amount').value;
  const r = await api('POST', '/loan/apply', { productId, accountNumber, amount });
  if (r.ok) {
    toast('대출 신청이 완료되었습니다.', 'success');
    closeModal('loan-apply-modal');
    await loadAccounts();
    populateAccountSelects(['la-account']);
  } else { toast(r.text, 'error'); }
}

async function loadMyLoans() {
  const r  = await api('GET', '/loan/my');
  const el = document.getElementById('loan-my');
  if (!r.ok || !r.json || !r.json.length) { el.innerHTML = '<div class="empty">대출 내역이 없습니다.</div>'; return; }
  el.innerHTML = r.json.map(l => `
    <div class="loan-item">
      <div class="item-header">
        <div class="item-title">${l.productName || '대출상품'}</div>
        <span class="badge ${l.status === 'ACTIVE' ? 'badge-blue' : 'badge-gray'}">${l.status === 'ACTIVE' ? '상환중' : '완납'}</span>
      </div>
      <div class="item-details">
        <div class="item-detail-row"><div class="detail-label">대출원금</div><div class="detail-value">${fmt(l.principal)}</div></div>
        <div class="item-detail-row"><div class="detail-label">잔여원금</div><div class="detail-value" style="color:var(--red)">${fmt(l.remainingPrincipal)}</div></div>
        <div class="item-detail-row"><div class="detail-label">금리</div><div class="detail-value">${l.annualRate}%</div></div>
        <div class="item-detail-row"><div class="detail-label">월납입</div><div class="detail-value">${fmt(l.monthlyPayment)}</div></div>
      </div>
      ${l.status === 'ACTIVE' ? `<div class="item-actions">
        <button class="btn-ghost" onclick="openRepayLoan(${l.id})">상환</button>
      </div>` : ''}
    </div>`).join('');
}

function openRepayLoan(loanId) {
  document.getElementById('lr-loan-id').value = loanId;
  document.getElementById('lr-amount').value = '';
  populateAccountSelects(['lr-account']);
  openModal('loan-repay-modal');
}

async function doRepayLoan() {
  const loanId        = document.getElementById('lr-loan-id').value;
  const accountNumber = document.getElementById('lr-account').value;
  const amount        = document.getElementById('lr-amount').value;
  const r = await api('POST', '/loan/repay', { loanId, accountNumber, amount });
  if (r.ok) { toast('상환 완료', 'success'); closeModal('loan-repay-modal'); await loadMyLoans(); await loadAccounts(); }
  else { toast(r.text, 'error'); }
}
