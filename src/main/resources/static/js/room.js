import { api, user, logout } from './api.js';

if (!user) logout();
const roomId = new URLSearchParams(location.search).get('id');
const end = document.querySelector('#end');
const status = document.querySelector('#status');
const showError = e => { document.querySelector('[role=alert]').textContent = e.message; };

async function enter() {
  if (!/^\d+$/.test(roomId)) throw new Error('Invalid room ID');
  const path = '/rooms/' + roomId;
  const room = await api(path);
  document.querySelector('#code').textContent = 'Room ' + room.code;
  status.textContent = room.status;
  end.hidden = user.id !== room.interviewerId || room.status === 'ENDED';
  end.onclick = async () => {
    try {
      await api(path + '/end', {});
      location.reload();
    } catch (e) { showError(e); }
  };
}

if (user) enter().catch(showError);
