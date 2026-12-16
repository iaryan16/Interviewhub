import { api, user } from './api.js';

// Allow only known destinations. Never navigate to an arbitrary URL from the query string.
const destination = new URLSearchParams(location.search).get('next') === 'admin'
  ? '/admin.html' : '/dashboard.html';
if (user) location.replace(destination);
const form = document.querySelector('#auth');
const toggle = document.querySelector('#switch');
const error = document.querySelector('[role=alert]');
const submit = form.querySelector('[type=submit]');
const peek = form.querySelector('.peek');
const password = form.elements.password;
let registering = false;

function reveal(visible) {
  password.type = visible ? 'text' : 'password';
  peek.setAttribute('aria-label', visible ? 'Hide password' : 'Show password');
  peek.querySelector('use').setAttribute('href', '/assets/icons.svg#' + (visible ? 'eye-closed' : 'eye'));
}
peek.onclick = () => reveal(password.type === 'password');

toggle.onclick = () => {
  registering = !registering;
  for (const field of [form.elements.name, form.elements.role]) {
    field.disabled = field.parentElement.hidden = !registering;
  }
  reveal(false);
  password.autocomplete = registering ? 'new-password' : 'current-password';
  password.placeholder = registering ? 'At least 8 characters' : 'Enter your password';
  document.title = (registering ? 'Register' : 'Sign in') + ' · InterviewHub';
  document.querySelector('h1').textContent = registering ? 'Create your account' : 'Sign in to InterviewHub';
  submit.querySelector('span').textContent = registering ? 'Create account' : 'Sign in';
  document.querySelector('.switch-line span').textContent = registering
    ? 'Already have an account?' : 'Don’t have an account?';
  toggle.textContent = registering ? 'Sign in' : 'Create an account';
  error.textContent = '';
  (registering ? form.elements.name : form.elements.email).focus();
};

form.onsubmit = async event => {
  event.preventDefault();
  submit.disabled = toggle.disabled = true;
  try {
    const account = await api('/auth/' + (registering ? 'register' : 'login'), Object.fromEntries(new FormData(form)));
    sessionStorage.setItem('interviewhub', JSON.stringify(account));
    location.replace(destination);
  } catch (e) {
    error.textContent = e.message;
  } finally {
    submit.disabled = toggle.disabled = false;
  }
};
