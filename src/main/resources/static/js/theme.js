(() => {
  const KEY = 'gg-theme';
  const root = document.documentElement;

  const prefersDark = () =>
    window.matchMedia && window.matchMedia('(prefers-color-scheme: dark)').matches;

  function apply(theme) {
    const t = theme === 'dark' ? 'dark' : 'light';

    // Aplica a tu CSS y a Bootstrap 5.3
    root.setAttribute('data-theme', t);
    root.setAttribute('data-bs-theme', t);

    // Feedback visual (icono + accesibilidad)
    const icon = document.getElementById('themeIcon');
    if (icon) icon.className = t === 'light' ? 'bi bi-moon-fill' : 'bi bi-sun-fill';

    const btn = document.getElementById('themeToggle');
    if (btn) {
      const label = t === 'light' ? 'Cambiar a tema oscuro' : 'Cambiar a tema claro';
      btn.setAttribute('aria-label', label);
      btn.setAttribute('title', label);
    }

    // Color de barra del navegador en móviles
    const meta = document.getElementById('meta-theme-color');
    if (meta) meta.setAttribute('content', t === 'dark' ? '#0f172a' : '#ffffff');
  }

  // Preferencia guardada (protegido por try/catch)
  let saved = null;
  try { saved = localStorage.getItem(KEY); } catch (_) {}

  const initial = saved || (prefersDark() ? 'dark' : 'light');
  apply(initial);

  // Toggle
  window.addEventListener('DOMContentLoaded', () => {
    const btn = document.getElementById('themeToggle');
    if (btn) {
      btn.addEventListener('click', () => {
        const next = root.getAttribute('data-theme') === 'dark' ? 'light' : 'dark';
        try { localStorage.setItem(KEY, next); } catch (_) {}
        apply(next);
      });
    }
  });

  // Sincroniza entre pestañas
  window.addEventListener('storage', (e) => {
    if (e.key === KEY && e.newValue) apply(e.newValue);
  });

  // Si no hay preferencia guardada, respeta cambios del SO
  if (!saved && window.matchMedia) {
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    const handler = (e) => apply(e.matches ? 'dark' : 'light');
    if (mq.addEventListener) mq.addEventListener('change', handler);
    else if (mq.addListener) mq.addListener(handler); // Safari viejo
  }
})();
