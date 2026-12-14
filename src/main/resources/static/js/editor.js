const vs = 'https://cdn.jsdelivr.net/npm/monaco-editor@0.52.2/min/vs';
let loading;
function loadMonaco() {
  return loading ??= new Promise((resolve, reject) => {
    const script = document.createElement('script');
    script.src = vs + '/loader.js';
    script.onerror = reject;
    script.onload = () => {
      const worker = 'self.MonacoEnvironment={baseUrl:"' + vs + '/../"};' +
        'importScripts("' + vs + '/base/worker/workerMain.js");';
      window.MonacoEnvironment = {getWorkerUrl: () => 'data:text/javascript;charset=utf-8,' + encodeURIComponent(worker)};
      window.require.config({paths:{vs}});
      window.require(['vs/editor/editor.main'], () => resolve(window.monaco), reject);
    };
    document.head.append(script);
  });
}

export function createEditor(send, userId, showError, root = document) {
  const host = root.querySelector('#editor');
  const fallback = host.querySelector('textarea');
  const select = root.querySelector('#language');
  const info = root.querySelector('#editorInfo');
  let editor, timer, applying = false, version = 0, writer = userId;
  const value = () => editor ? editor.getValue() : fallback.value;

  function publish() {
    const content = value();
    if (content.length > 60000) return showError(new Error('Shared code is limited to 60,000 characters.'));
    send('code', {content, version, writer});
  }
  function changed() {
    // setValue also emits a change. Only a local edit should schedule a new broadcast.
    if (applying) return;
    version++;
    writer = userId;
    clearTimeout(timer);
    timer = setTimeout(publish, 300);
  }

  fallback.oninput = changed;
  select.onchange = () => {
    if (editor) window.monaco.editor.setModelLanguage(editor.getModel(), select.value);
    send('lang', {language:select.value});
  };

  loadMonaco().then(monaco => {
    fallback.remove();
    editor = monaco.editor.create(host, {
      value:fallback.value, language:select.value, theme:'vs-dark', automaticLayout:true,
      minimap:{enabled:false}, fontSize:15, padding:{top:14}, scrollBeyondLastLine:false
    });
    editor.onDidChangeModelContent(changed);
    info.textContent = 'Shared editor';
  }).catch(() => {
    if (!editor) host.replaceChildren(fallback);
    info.textContent = 'Plain text · Monaco unavailable';
  });

  function receive({type, data}) {
    if (type === 'lang' && [...select.options].some(o => o.value === data?.language)) {
      select.value = data.language;
      if (editor) window.monaco.editor.setModelLanguage(editor.getModel(), select.value);
    }
    if (type !== 'code' || typeof data?.content !== 'string' || data.content.length > 60000) return;
    // Break simultaneous snapshot ties consistently on both screens. This does not merge edits.
    const next = Number.isSafeInteger(data.version) ? data.version : version + 1;
    const author = Number.isSafeInteger(data.writer) ? data.writer : 0;
    if (next < version || (next === version && version > 0 && author < writer)) return;
    clearTimeout(timer);
    version = next;
    writer = author;
    if (value() === data.content) return;
    applying = true;
    try {
      if (editor) editor.setValue(data.content);
      else fallback.value = data.content;
    } finally {
      applying = false;
    }
  }

  return {
    value, language: () => select.value, receive,
    snapshot() {
      send('lang', {language:select.value});
      publish();
    }
  };
}
