/* ── 통계 ── */
function initStats() {
  const now = new Date();
  document.getElementById('stat-year').value    = now.getFullYear();
  document.getElementById('stat-d-year').value  = now.getFullYear();
  document.getElementById('stat-d-month').value = now.getMonth() + 1;
  document.getElementById('stat-s-year').value  = now.getFullYear();
  document.getElementById('stat-s-month').value = now.getMonth() + 1;
}

function showStatTab(name, btn) {
  document.querySelectorAll('.stat-tab').forEach(t => { t.classList.remove('active'); t.classList.add('hidden'); });
  document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
  document.getElementById('stat-' + name).classList.remove('hidden');
  document.getElementById('stat-' + name).classList.add('active');
  btn.classList.add('active');
}

async function loadMonthly() {
  const year = document.getElementById('stat-year').value;
  const r    = await api('GET', `/stats/monthly?year=${year}`);
  const el   = document.getElementById('monthly-chart');
  if (!r.ok || !r.json) { el.innerHTML = '<div class="empty">데이터 없음</div>'; return; }
  const data   = r.json;
  const maxVal = Math.max(...data.map(d => Math.max(d.totalIncome || 0, d.totalExpense || 0)), 1);
  el.innerHTML = `<div class="card">
    <div class="legend">
      <div class="legend-item"><div class="legend-dot" style="background:var(--green)"></div>입금</div>
      <div class="legend-item"><div class="legend-dot" style="background:var(--red)"></div>출금</div>
    </div>
    <div class="bar-chart">${data.map(d => `
      <div class="bar-col">
        <div class="bar-value">${d.totalIncome ? (d.totalIncome / 10000).toFixed(0) + '만' : ''}</div>
        <div class="bar income"  style="height:${Math.round((d.totalIncome  || 0) / maxVal * 140)}px"></div>
        <div class="bar expense" style="height:${Math.round((d.totalExpense || 0) / maxVal * 140)}px"></div>
        <div class="bar-label">${d.month}월</div>
      </div>`).join('')}
    </div>
  </div>`;
}

async function loadDaily() {
  const year  = document.getElementById('stat-d-year').value;
  const month = document.getElementById('stat-d-month').value;
  const r     = await api('GET', `/stats/daily?year=${year}&month=${month}`);
  const el    = document.getElementById('daily-chart');
  if (!r.ok || !r.json) { el.innerHTML = '<div class="empty">데이터 없음</div>'; return; }
  const data   = r.json;
  const maxVal = Math.max(...data.map(d => Math.max(d.totalIncome || 0, d.totalExpense || 0)), 1);
  el.innerHTML = `<div class="card">
    <div class="legend">
      <div class="legend-item"><div class="legend-dot" style="background:var(--green)"></div>입금</div>
      <div class="legend-item"><div class="legend-dot" style="background:var(--red)"></div>출금</div>
    </div>
    <div class="bar-chart" style="overflow-x:auto">${data.map(d => `
      <div class="bar-col" style="min-width:24px">
        <div class="bar income"  style="height:${Math.round((d.totalIncome  || 0) / maxVal * 140)}px"></div>
        <div class="bar expense" style="height:${Math.round((d.totalExpense || 0) / maxVal * 140)}px"></div>
        <div class="bar-label">${d.day}</div>
      </div>`).join('')}
    </div>
  </div>`;
}

async function loadSummary() {
  const year  = document.getElementById('stat-s-year').value;
  const month = document.getElementById('stat-s-month').value;
  const r     = await api('GET', `/stats/summary?year=${year}&month=${month}`);
  const el    = document.getElementById('summary-data');
  if (!r.ok || !r.json) { el.innerHTML = '<div class="empty">데이터 없음</div>'; return; }
  const s = r.json;
  el.innerHTML = `<div class="card">
    <div class="rate-list">
      <div class="rate-item"><div class="rate-currency">총 입금</div><div class="rate-value" style="color:var(--green)">${fmt(s.totalIncome || 0)}</div></div>
      <div class="rate-item"><div class="rate-currency">총 출금</div><div class="rate-value" style="color:var(--red)">${fmt(s.totalExpense || 0)}</div></div>
      <div class="rate-item"><div class="rate-currency">총 이체</div><div class="rate-value">${fmt(s.totalTransfer || 0)}</div></div>
      <div class="rate-item"><div class="rate-currency">거래 건수</div><div class="rate-value">${s.count || 0}건</div></div>
    </div>
  </div>`;
}
