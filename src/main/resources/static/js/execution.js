import { api } from './api.js';

const languages = {java:62, python:71, javascript:63, cpp:54};

export function setupExecution(roomId, editor) {
  const output = document.querySelector('#output');
  const run = document.querySelector('#run');
  function display(result) {
    const heading = result.status + (result.time ? ' · ' + result.time + ' s' : '');
    output.textContent = [heading, result.stdout, result.stderr, result.compileOutput].filter(Boolean).join('\n');
  }

  run.onclick = async () => {
    const code = editor.value();
    if (!code.trim()) {
      output.textContent = 'Enter code first.';
      return;
    }
    run.disabled = true;
    output.textContent = 'Running…';
    try {
      display(await api('/run?roomId=' + roomId, {
        code, languageId:languages[editor.language()], stdin:document.querySelector('#stdin').value
      }));
    } catch (e) {
      output.textContent = e.message;
    } finally {
      run.disabled = false;
    }
  };
  return display;
}
