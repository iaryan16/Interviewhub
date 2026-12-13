import { api, user } from './api.js';

export async function review(room, showError) {
  document.querySelector('#review').hidden = false;
  const summary = document.querySelector('#summary');
  const form = document.querySelector('#feedback');
  if (user.id !== room.interviewerId) {
    summary.textContent = 'Thank you for taking part.';
    return;
  }
  function saved(feedback) {
    form.hidden = true;
    summary.textContent = 'Rating ' + feedback.rating + '/5 · ' + feedback.recommendation + '\n\n' + feedback.notes;
  }
  const history = await api('/interviews');
  const existing = history.find(item => item.room.id === room.id)?.feedback;
  if (existing) return saved(existing);
  form.hidden = false;
  form.onsubmit = async event => {
    event.preventDefault();
    const button = form.querySelector('button');
    button.disabled = true;
    try {
      const data = Object.fromEntries(new FormData(form));
      data.rating = Number(data.rating);
      saved(await api('/rooms/' + room.id + '/feedback', data));
      document.querySelector('[role=alert]').textContent = '';
    } catch (e) { showError(e); }
    finally { button.disabled = false; }
  };
}
