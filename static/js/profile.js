/* ── 프로필 ── */
async function loadProfile() {
  const r = await api('GET', '/me');
  if (!r.ok || !r.json) return;
  const u = r.json;
  document.getElementById('profile-info').innerHTML = `
    <div class="profile-row"><span class="profile-key">아이디</span><span class="profile-val">${u.username}</span></div>
    <div class="profile-row"><span class="profile-key">이름</span><span class="profile-val">${u.name || '-'}</span></div>
    <div class="profile-row"><span class="profile-key">이메일</span><span class="profile-val">${u.email || '-'}</span></div>`;
  const img        = document.getElementById('profile-img');
  const avatarText = document.getElementById('profile-avatar-text');
  img.onload  = () => { img.style.display = 'block'; avatarText.style.display = 'none'; };
  img.onerror = () => { img.style.display = 'none';  avatarText.style.display = 'flex'; };
  img.src = `${API}/profile?username=${u.username}&t=${Date.now()}`;
}

async function uploadProfile() {
  const fileInput = document.getElementById('profile-file');
  const msg       = document.getElementById('profile-msg');
  if (!fileInput.files.length) { msg.className = 'msg err'; msg.textContent = '파일을 선택하세요.'; return; }
  const formData = new FormData();
  formData.append('file', fileInput.files[0]);
  const res  = await fetch(`${API}/upload`, { method: 'POST', headers: authHeader(), body: formData });
  const text = await res.text();
  if (res.ok) { msg.className = 'msg ok'; msg.textContent = '업로드 완료!'; await loadProfile(); }
  else { msg.className = 'msg err'; msg.textContent = text; }
}

async function changePassword() {
  const oldPassword = document.getElementById('pw-old').value;
  const newPassword = document.getElementById('pw-new').value;
  const msg         = document.getElementById('pw-msg');
  const r = await api('POST', '/password/change', { oldPassword, newPassword });
  if (r.ok) {
    msg.className = 'msg ok'; msg.textContent = '비밀번호가 변경되었습니다.';
    document.getElementById('pw-old').value = '';
    document.getElementById('pw-new').value = '';
  } else { msg.className = 'msg err'; msg.textContent = r.text; }
}
