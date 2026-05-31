/* ── 인증 탭 ── */
document.querySelectorAll('.tab[data-tab]').forEach(btn => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.tab[data-tab]').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    document.querySelectorAll('.auth-form').forEach(f => f.classList.add('hidden'));
    document.getElementById(btn.dataset.tab + '-form').classList.remove('hidden');
  });
});

document.getElementById('login-form').addEventListener('submit', async e => {
  e.preventDefault();
  const username = document.getElementById('login-username').value.trim();
  const password = document.getElementById('login-password').value;
  const r = await api('POST', '/login', { username, password });
  if (r.ok) {
    token = r.text.trim();
    localStorage.setItem('token', token);
    await initApp();
  } else {
    document.getElementById('login-error').textContent = r.text || '로그인 실패';
  }
});

document.getElementById('register-form').addEventListener('submit', async e => {
  e.preventDefault();
  const username = document.getElementById('reg-username').value.trim();
  const password = document.getElementById('reg-password').value;
  const name     = document.getElementById('reg-name').value.trim();
  const email    = document.getElementById('reg-email').value.trim();
  const r = await api('POST', '/register', { username, password, name, email });
  if (r.ok) {
    toast('회원가입 완료! 로그인하세요.', 'success');
    document.querySelector('.tab[data-tab="login"]').click();
  } else {
    document.getElementById('reg-error').textContent = r.text || '회원가입 실패';
  }
});

document.getElementById('logout-btn').addEventListener('click', async () => {
  await api('POST', '/logout', {});
  token = null;
  localStorage.removeItem('token');
  currentUser = null;
  closeSse();
  document.getElementById('app').classList.add('hidden');
  document.getElementById('auth-screen').classList.remove('hidden');
});

/* ── 앱 초기화 ── */
async function initApp() {
  const r = await api('GET', '/me');
  if (!r.ok) { token = null; localStorage.removeItem('token'); return; }
  currentUser = r.json || { username: r.text };
  document.getElementById('auth-screen').classList.add('hidden');
  document.getElementById('app').classList.remove('hidden');
  const u = currentUser.username || '';
  document.getElementById('nav-username').textContent = currentUser.name || u;
  document.getElementById('nav-avatar').textContent   = (currentUser.name || u).charAt(0).toUpperCase();
  await loadAccounts();
  const initPage = window.location.hash.replace('#/', '') || 'dashboard';
  await renderPage(initPage);
  startAlertSse();
}

/* ── 라우터 ── */
async function renderPage(page) {
  document.querySelectorAll('.nav-item').forEach(n => n.classList.remove('active'));
  const link = document.querySelector(`.nav-item[data-page="${page}"]`);
  if (link) link.classList.add('active');
  const res = await fetch(`/static/pages/${page}.html`);
  document.querySelector('.main-content').innerHTML = await res.text();
  switch (page) {
    case 'dashboard':    await loadDashboard(); break;
    case 'accounts':     await loadAccountList(); break;
    case 'transfer':     populateAccountSelects(['transfer-from']); break;
    case 'transactions': await setupTransactions(); break;
    case 'stats':        initStats(); break;
    case 'savings':      await loadSavingsProducts(); break;
    case 'loans':        await loadLoanProducts(); break;
    case 'exchange':     await loadExchangeRates(); populateAccountSelects(['ex-account']); break;
    case 'qr':           populateAccountSelects(['qr-account', 'qr-pay-account']); break;
    case 'chat':         startChatSse(chatRoom); break;
    case 'alerts':       await loadAlerts(); break;
    case 'profile':      await loadProfile(); break;
  }
}

window.addEventListener('hashchange', async () => {
  const page = window.location.hash.replace('#/', '') || 'dashboard';
  await renderPage(page);
});

/* ── 부팅 ── */
(async () => { if (token) await initApp(); })();
