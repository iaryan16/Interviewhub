// Each split is local to this browser. Changing the layout never sends a code update.
export function setupSplitters(panes) {
  setup(panes, 'editor', 0.68, 145, 96);
  setup(panes.querySelector('.console'), 'input', 0.42, 105, 105);
}

function setup(container, name, initial, minFirst, minSecond) {
  const divider = container.querySelector(':scope > .splitter');
  const columns = divider.getAttribute('aria-orientation') === 'vertical';
  const axis = columns ? 'clientX' : 'clientY';
  const dimension = columns ? 'clientWidth' : 'clientHeight';
  const key = 'interviewhub.split.' + name;
  let ratio = initial;
  let drag = null;

  try {
    const saved = Number(localStorage.getItem(key));
    if (saved > 0 && saved < 1) ratio = saved;
  } catch { /* Preferences are optional in private browsing. */ }

  const available = () => container[dimension] - divider[dimension];
  const percent = n => Math.round(n * 100);

  function render(requested) {
    const size = available();
    if (size <= 0) return;
    // Clamp the rendered split on small screens without losing a wider desktop preference.
    const min = Math.min(0.5, minFirst / size);
    const max = Math.max(0.5, 1 - minSecond / size);
    const value = Math.min(max, Math.max(min, requested ?? ratio));
    if (requested !== undefined) ratio = value;
    container.style.setProperty('--split', Math.round(size * value) + 'px');
    divider.setAttribute('aria-valuemin', percent(min));
    divider.setAttribute('aria-valuemax', percent(max));
    divider.setAttribute('aria-valuenow', percent(value));
    divider.setAttribute('aria-valuetext', (columns ? 'Input ' : 'Editor ') + percent(value) + '%');
  }

  function save() {
    try { localStorage.setItem(key, String(ratio)); } catch { /* In-memory only. */ }
  }

  function reset() {
    render(initial);
    save();
  }

  divider.addEventListener('pointerdown', event => {
    if (!event.isPrimary || event.button !== 0 || drag) return;
    divider.setPointerCapture(event.pointerId);
    drag = {id:event.pointerId, position:event[axis], size:divider.previousElementSibling[dimension]};
    divider.classList.add('dragging');
    event.preventDefault();
  });
  divider.addEventListener('pointermove', event => {
    if (drag?.id !== event.pointerId) return;
    render((drag.size + event[axis] - drag.position) / available());
  });
  divider.addEventListener('lostpointercapture', () => {
    drag = null;
    divider.classList.remove('dragging');
    save();
  });
  divider.addEventListener('dblclick', reset);
  divider.addEventListener('keydown', event => {
    const arrows = columns ? ['ArrowLeft', 'ArrowRight'] : ['ArrowUp', 'ArrowDown'];
    const current = divider.previousElementSibling[dimension] / available();
    const step = event.shiftKey ? 0.1 : 0.025;
    switch (event.key) {
      case arrows[0]: render(current - step); break;
      case arrows[1]: render(current + step); break;
      case 'Home': render(0); break;
      case 'End': render(1); break;
      case 'Enter': reset(); break;
      default: return;
    }
    event.preventDefault();
    save();
  });
  render();
  new ResizeObserver(() => render()).observe(container);
}
