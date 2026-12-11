export function createChat(send, root = document) {
  const form = root.querySelector('#chat');
  const input = form.querySelector('input');
  const messages = root.querySelector('#messages');

  function enable(enabled) {
    input.disabled = form.querySelector('button').disabled = !enabled;
    input.placeholder = enabled ? 'Message your peer' : 'Waiting for peer';
  }

  function display(message, mine) {
    if (typeof message !== 'string' || message.length > 2000) return;
    const row = document.createElement('p');
    const label = document.createElement('strong');
    label.textContent = mine ? 'You' : 'Peer';
    if (mine) label.className = 'own';
    row.append(label, document.createTextNode(message));
    messages.append(row);
    messages.scrollTop = messages.scrollHeight;
  }

  enable(false);
  form.onsubmit = event => {
    event.preventDefault();
    const message = input.value.trim();
    if (message && send('chat', {message})) {
      display(message, true);
      input.value = '';
    }
  };
  return {enable, receive: data => display(data?.message, false)};
}
