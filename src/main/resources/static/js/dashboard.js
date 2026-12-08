import { api, logout, user } from './api.js';

if (!user) logout();
document.querySelector('#logout').onclick = logout;
document.querySelector('#welcome').textContent = 'Hello, ' + (user?.name || '');
