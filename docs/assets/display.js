(() => {
  const root = document.documentElement;
  const theme = document.getElementById('theme');
  const palette = document.getElementById('palette');

  function apply(key, value) {
    root.dataset[key] = value;
    try { localStorage.setItem('starforge.docs.' + key, value); } catch (_) {}
  }
  function labelTheme() {
    const light = root.dataset.theme === 'light';
    theme.textContent = light ? 'Dark' : 'Light';
    theme.setAttribute('aria-label', 'Switch to ' + theme.textContent.toLowerCase() + ' theme');
  }
  labelTheme();
  theme.addEventListener('click', () => {
    apply('theme', root.dataset.theme === 'light' ? 'dark' : 'light');
    labelTheme();
  });
  palette.value = root.dataset.palette || 'default';
  palette.addEventListener('change', () => apply('palette', palette.value));
})();
