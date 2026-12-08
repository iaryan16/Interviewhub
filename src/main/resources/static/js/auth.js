import { api, user } from './api.js';

if (user) location.replace('/dashboard.html');
const form = document.querySelector('#auth');
const toggle = document.querySelector('#switch');
const error = document.querySelector('[role=alert]');
const submit = form.querySelector('button');
let registering = false;

toggle.onclick = () => {
  registering = !registering;
  for (const field of [form.elements.name, form.elements.role]) {
    field.disabled = field.parentElement.hidden = !registering;
  }
  form.elements.password.autocomplete = registering ? 'new-password' : 'current-password';
  document.querySelector('h1').textContent = registering ? 'Create your account' : 'Welcome back';
  submit.textContent = registering ? 'Register' : 'Sign in';
  toggle.textContent = registering ? 'Already registered? Sign in' : 'Create an account';
  error.textContent = '';
};

form.onsubmit = async event => {
  event.preventDefault();
  submit.disabled = toggle.disabled = true;
  try {
    const account = await api('/auth/' + (registering ? 'register' : 'login'), Object.fromEntries(new FormData(form)));
    sessionStorage.setItem('interviewhub', JSON.stringify(account));
    location.replace('/dashboard.html');
  } catch (e) {
    error.textContent = e.message;
  } finally {
    submit.disabled = toggle.disabled = false;
  }
};
