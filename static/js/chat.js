/* ── 채팅 ── */
function startChatSse(room) {
  if (chatSSE) { chatSSE.close(); chatSSE = null; }
  document.getElementById('chat-messages').innerHTML = '';
  chatRoom = room;
  chatSSE = new EventSource(`${API}/chat/stream?room=${room}`);
  chatSSE.onmessage = e => {
    try { appendChatMsg(JSON.parse(e.data)); } catch {}
  };
  chatSSE.onerror = () => {};
}

function appendChatMsg(m) {
  const el    = document.getElementById('chat-messages');
  const isMine = m.username === currentUser?.username;
  const div   = document.createElement('div');
  div.className = 'chat-msg' + (isMine ? ' mine' : '');
  div.innerHTML = `
    ${!isMine ? `<div class="msg-sender">${m.username}</div>` : ''}
    <div class="msg-bubble">${m.message.replace(/</g, '&lt;')}</div>`;
  el.appendChild(div);
  el.scrollTop = el.scrollHeight;
}

async function sendChat() {
  const input   = document.getElementById('chat-input');
  const message = input.value.trim();
  if (!message) return;
  const r = await api('POST', '/chat/send', { room: chatRoom, message });
  if (r.ok) { input.value = ''; }
  else { toast(r.text, 'error'); }
}

function joinRoom(room, el) {
  document.querySelectorAll('.room-item').forEach(r => r.classList.remove('active'));
  el.classList.add('active');
  startChatSse(room);
}

function closeSse() {
  if (chatSSE)  { chatSSE.close();  chatSSE  = null; }
  if (alertSSE) { alertSSE.close(); alertSSE = null; }
}
