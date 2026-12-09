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
