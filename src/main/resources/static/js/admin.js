import { api, logout, user } from './api.js';

const filter = document.querySelector('#filter');
const directory = document.querySelector('.history');
const controls = document.querySelector('#controls');
const table = document.querySelector('table');
const summary = document.querySelector('[role=status]');
const error = document.querySelector('[role=alert]');
const prev = document.querySelector('#prev');
const next = document.querySelector('#next');
let page = 0;

async function load(index) {
  filter.disabled = prev.disabled = next.disabled = true;
  table.tBodies[0].replaceChildren();
  summary.textContent = 'Loading users…';
  error.textContent = '';
  try {
    const params = new URLSearchParams({page: index, size: 25});
    if (filter.value) params.set('role', filter.value);
    const result = await api('/admin/users?' + params);
    page = result.page;
    for (const account of result.users) {
      const row = table.tBodies[0].insertRow();
      const role = account.role === 'INTERVIEWER' ? 'Interviewer' : 'Candidate';
      for (const value of [account.id, account.name, account.email, role]) {
        row.insertCell().textContent = value;
      }
    }
    const start = page * result.size;
    summary.textContent = result.users.length
      ? (start + 1) + '–' + (start + result.users.length) + ' of ' + result.totalElements
      : 'No users found';
    filter.disabled = false;
    table.hidden = !result.users.length;
    controls.hidden = result.totalPages <= 1;
    prev.disabled = page === 0;
    next.disabled = page + 1 >= result.totalPages;
  } catch (e) {
    directory.hidden = true;
    error.textContent = e.status === 403
      ? 'This account does not have admin access. Sign out and use the account granted access.'
      : e.message;
  }
}

document.querySelector('#logout').onclick = () => logout();
filter.onchange = () => load(0);
prev.onclick = () => load(page - 1);
next.onclick = () => load(page + 1);
if (!user) logout('admin');
else load(0);

// A restored history entry must recheck access before displaying any previous rows.
window.addEventListener('pagehide', () => table.tBodies[0].replaceChildren());
window.addEventListener('pageshow', event => {
  if (event.persisted) location.reload();
});
