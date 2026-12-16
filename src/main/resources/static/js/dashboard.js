import { api, logout, user } from './api.js';

if (!user) logout();
const interviewer = user?.role === 'INTERVIEWER';
const name = user?.name || '';
const parts = name.trim().split(/\s+/);
document.querySelector('#logout').onclick = logout;
document.querySelector('#name').textContent = name;
document.querySelector('#role').textContent = interviewer ? 'Interviewer' : 'Candidate';
document.querySelector('.avatar').textContent = parts.slice(0, 2).map(part => part[0]).join('').toUpperCase();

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

create.querySelector('button').onclick = e => openRoom('/rooms', e.currentTarget);
join.onsubmit = e => {
  e.preventDefault();
  openRoom('/rooms/join/' + encodeURIComponent(join.elements.code.value.trim()), join.querySelector('button'));
};

function addInterview(table, {room, participant, feedback}) {
  const row = table.tBodies[0].insertRow();
  const date = new Date(room.createdAt);
  row.insertCell().textContent = room.code;
  row.insertCell().textContent = participant || '—';
  const when = row.insertCell();
  when.textContent = date.toLocaleDateString(undefined, {day:'numeric', month:'short', year:'numeric'});
  const time = document.createElement('small');
  time.textContent = date.toLocaleTimeString(undefined, {hour:'2-digit', minute:'2-digit'});
  when.append(time);
  const badge = document.createElement('span');
  badge.className = 'status';
  badge.dataset.status = room.status;
  badge.textContent = room.status[0] + room.status.slice(1).toLowerCase();
  row.insertCell().append(badge);

  const action = row.insertCell();
  if (room.status !== 'ENDED' || interviewer) {
    const link = document.createElement('a');
    link.className = 'text-link';
    link.href = '/room.html?id=' + room.id;
    link.textContent = room.status !== 'ENDED' ? 'Open room' : feedback ? 'View feedback' : 'Add feedback';
    action.append(link);
  }
}

async function history() {
  const interviews = await api('/interviews');
  const empty = document.querySelector('#empty');
  const table = document.querySelector('table');
  empty.hidden = interviews.length > 0;
  table.hidden = !interviews.length;
  if (!interviews.length) {
    empty.querySelector('strong').textContent = 'No interviews yet';
    const help = empty.querySelector('p');
    help.textContent = interviewer
      ? 'Create a room, then share its code with your candidate.'
      : 'Enter the room code from your interviewer to join.';
    help.hidden = false;
  }
  for (const interview of interviews) addInterview(table, interview);
}
if (user) {
  history().catch(e => { document.querySelector('#empty').textContent = e.message; });
  // Grants can change while the tab is signed in. The API checks each directory request too.
  api('/auth/me').then(account => {
    document.querySelector('#users').hidden = !account.admin;
  }).catch(e => { document.querySelector('[role=alert]').textContent = e.message; });
}
