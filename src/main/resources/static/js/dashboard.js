import { api, logout, user } from './api.js';

if (!user) logout();
document.querySelector('#logout').onclick = logout;
document.querySelector('#welcome').textContent = 'Hello, ' + (user?.name || '');

const interviewer = user?.role === 'INTERVIEWER';
const create = document.querySelector('#create');
const join = document.querySelector('#join');
create.hidden = !interviewer;
join.hidden = interviewer;

async function openRoom(path, button) {
  button.disabled = true;
  try {
    const room = await api(path, {});
    location.assign('/room.html?id=' + room.id);
  } catch (e) {
    document.querySelector('[role=alert]').textContent = e.message;
    button.disabled = false;
  }
}

create.querySelector('button').onclick = e => openRoom('/rooms', e.target);
join.onsubmit = e => {
  e.preventDefault();
  openRoom('/rooms/join/' + encodeURIComponent(join.elements.code.value.trim()), join.querySelector('button'));
};

async function history() {
  const interviews = await api('/interviews');
  const empty = document.querySelector('#empty');
  const table = document.querySelector('table');
  empty.textContent = 'Your interviews will appear here.';
  empty.hidden = interviews.length > 0;
  table.hidden = !interviews.length;
  for (const {room, participant, feedback} of interviews) {
    const row = table.tBodies[0].insertRow();
    const date = new Date(room.createdAt).toLocaleString();
    for (const item of [room.code, participant || '—', date, room.status]) {
      row.insertCell().textContent = item;
    }
    if (room.status !== 'ENDED' || interviewer) {
      const link = document.createElement('a');
      link.href = '/room.html?id=' + room.id;
      link.textContent = room.status !== 'ENDED' ? 'Open room' : feedback ? 'View feedback' : 'Add feedback';
      row.insertCell().append(link);
    } else row.insertCell();
  }
}
if (user) history().catch(e => { document.querySelector('#empty').textContent = e.message; });
