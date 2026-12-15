// Apply the preference before the first paint, including on navigation between pages.
(() => {
  const key = 'interviewhub.theme';
  const root = document.documentElement;
  const system = matchMedia('(prefers-color-scheme: dark)');
  let preference;
  try { preference = localStorage.getItem(key); } catch { /* Storage can be disabled. */ }

  function apply() {
    const dark = preference ? preference === 'dark' : system.matches;
    const theme = dark ? 'dark' : 'light';
    if (root.dataset.theme !== theme) {
      root.dataset.theme = theme;
      document.dispatchEvent(new CustomEvent('themechange', {detail: theme}));
    }
    const button = document.querySelector('.theme-toggle');
    if (!button) return;
    const label = dark ? 'Light mode' : 'Dark mode';
    button.querySelector('span').textContent = label;
    button.setAttribute('aria-label', label);
    button.title = dark ? 'Switch to light mode' : 'Switch to dark mode';
  }

  apply();
  document.addEventListener('DOMContentLoaded', () => {
    apply();
    document.querySelector('.theme-toggle')?.addEventListener('click', () => {
      preference = root.dataset.theme === 'dark' ? 'light' : 'dark';
      apply();
      try { localStorage.setItem(key, preference); } catch { /* Keep the current page usable. */ }
    });
  });
  system.addEventListener('change', apply);
  window.addEventListener('storage', event => {
    if (event.key !== key && event.key !== null) return;
    preference = event.newValue;
    apply();
  });
})();
