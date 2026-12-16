import { api, deleteResource, logout, user } from './api.js';

const rooms = new URLSearchParams(location.search).get('view') === 'rooms';
const section = rooms ? 'rooms' : 'users';
const path = '/admin/' + section;
const filter = document.querySelector('#filter');
const directory = document.querySelector('.history');
const controls = document.querySelector('#controls');
const table = document.querySelector('table');
const summary = document.querySelector('#summary');
const error = document.querySelector('[role=alert]');
const notice = document.querySelector('#notice');
const prev = document.querySelector('#prev');
const next = document.querySelector('#next');
const dialog = document.querySelector('dialog');
const cascade = document.querySelector('#cascade');
const checkbox = cascade.querySelector('input');
const confirm = document.querySelector('#confirm');
const cancel = document.querySelector('#cancel');
let page = 0;
let pending;

document.querySelector('#' + section).setAttribute('aria-current', 'page');
document.querySelector('#role-filter').hidden = rooms;
const headings = rooms ? ['Room code', 'Interviewer', 'Candidate', 'Status', 'Actions']
                       : ['ID', 'Name', 'Email', 'Role', 'Actions'];
for (const heading of headings) {
  const th = document.createElement('th');
  th.textContent = heading;
  table.tHead.rows[0].append(th);
}

function addRow(entry) {
  const row = table.tBodies[0].insertRow();
  const values = rooms
    ? [entry.code, 'User #' + entry.interviewerId, entry.candidateId ? 'User #' + entry.candidateId : 'Unassigned']
    : [entry.id, entry.name, entry.email];
  for (const value of values) row.insertCell().textContent = value;
  const label = rooms ? entry.status : entry.role;
  const badge = document.createElement('span');
  if (rooms) {
    badge.className = 'status';
    badge.dataset.status = label;
  }
  badge.textContent = label[0] + label.slice(1).toLowerCase();
  row.insertCell().append(badge);

  const action = row.insertCell();
  if (!rooms && entry.id === user.id) {
    action.textContent = 'You';
    return;
  }
  const button = document.createElement('button');
  button.className = 'remove';
  button.textContent = 'Delete';
  button.setAttribute('aria-label', 'Delete ' + (rooms ? 'room ' + entry.code : entry.email));
  button.onclick = () => review(entry);
  action.append(button);
}

function showError(e) {
  if (e.status === 403) {
    directory.hidden = true;
    table.tBodies[0].replaceChildren();
    error.textContent = 'This account does not have admin access. Sign out and use the account granted access.';
  } else {
    error.textContent = e.message;
  }
}

async function load(index) {
  filter.disabled = prev.disabled = next.disabled = true;
  table.tBodies[0].replaceChildren();
  summary.textContent = 'Loading ' + section + '…';
  error.textContent = '';
  try {
    const params = new URLSearchParams({page: index, size: 25});
    if (!rooms && filter.value) params.set('role', filter.value);
    const result = await api(path + '?' + params);
    // Removing the last row can also remove the current page.
    if (index > 0 && index >= result.totalPages) return load(Math.max(0, result.totalPages - 1));
    page = result.page;
    const entries = result[section];
    entries.forEach(addRow);
    const start = page * result.size;
    summary.textContent = entries.length
      ? (start + 1) + '–' + (start + entries.length) + ' of ' + result.totalElements
      : 'No ' + section + ' found';
    table.hidden = !entries.length;
    controls.hidden = result.totalPages <= 1;
    prev.disabled = page === 0;
    next.disabled = page + 1 >= result.totalPages;
  } catch (e) {
    showError(e);
    summary.textContent = 'Could not load ' + section;
  } finally {
    filter.disabled = false;
  }
}

async function review(entry) {
  notice.textContent = error.textContent = '';
  const label = rooms ? 'room ' + entry.code : entry.email;
  const impact = document.querySelector('#impact');
  document.querySelector('#confirm-title').textContent = 'Delete ' + label + '?';
  confirm.textContent = rooms ? 'Delete room' : 'Delete user';
  confirm.disabled = checkbox.disabled = cascade.hidden = true;
  checkbox.checked = false;
  impact.textContent = 'Checking linked rooms…';
  dialog.showModal();
  const operation = {id: entry.id, label, count: 0};
  pending = operation;
  try {
    if (rooms) {
      impact.textContent = 'This permanently removes the room and any feedback from both participants’ histories. Connected participants will be disconnected.';
    } else {
      const result = await api('/admin/rooms?size=1&userId=' + entry.id);
      // The admin may have cancelled and opened a different confirmation while this request ran.
      if (pending !== operation) return;
      operation.count = result.totalElements;
      const count = operation.count;
      impact.textContent = count
        ? 'This permanently deletes the account and ' + count + ' linked room' + (count === 1 ? '' : 's') + '. Any live interviews in those rooms will stop.'
        : 'This permanently deletes the account. The user will lose access to InterviewHub.';
      checkbox.disabled = cascade.hidden = !count;
    }
    confirm.disabled = operation.count > 0;
  } catch (e) {
    if (pending !== operation) return;
    dialog.close();
    showError(e);
  }
}

checkbox.onchange = () => { confirm.disabled = !checkbox.checked; };
cancel.onclick = () => dialog.close();
dialog.onclose = () => { pending = null; };
dialog.oncancel = event => { if (cancel.disabled) event.preventDefault(); };
document.querySelector('#confirmation').onsubmit = async event => {
  event.preventDefault();
  if (!pending || confirm.disabled) return;
  const {id, label, count} = pending;
  confirm.disabled = cancel.disabled = checkbox.disabled = true;
  try {
    await deleteResource(path + '/' + id + (rooms ? '' : '?expectedRooms=' + count));
    notice.textContent = 'Deleted ' + label + '.';
    await load(page);
  } catch (e) {
    if (e.status === 404 || e.status === 409) await load(page);
    showError(e);
  } finally {
    cancel.disabled = false;
    dialog.close();
  }
};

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
