(function () {
  const STORAGE_KEY = "gg-theme";

  function applyTheme(theme) {
    if (theme) {
      document.documentElement.setAttribute("data-theme", theme);
    } else {
      document.documentElement.removeAttribute("data-theme");
    }
    updateToggleIcon();
  }

  function getSystemPrefersDark() {
    return window.matchMedia && window.matchMedia("(prefers-color-scheme: dark)").matches;
  }

  function getCurrentTheme() {
    return localStorage.getItem(STORAGE_KEY);
  }

  function setTheme(theme) {
    if (theme) {
      localStorage.setItem(STORAGE_KEY, theme);
    } else {
      localStorage.removeItem(STORAGE_KEY);
    }
    applyTheme(theme);
  }

  function toggleTheme() {
    const current = getCurrentTheme();
    // Si no hay preferencia guardada, deducimos del sistema
    const effective = current || (getSystemPrefersDark() ? "dark" : "light");
    const next = effective === "dark" ? "light" : "dark";
    setTheme(next);
  }

  function updateToggleIcon() {
    const btn = document.querySelector('[data-action="toggle-theme"]');
    if (!btn) return;
    const icon = btn.querySelector("i");
    const label = btn.querySelector(".theme-label");
    const isDark = (document.documentElement.getAttribute("data-theme") || (getSystemPrefersDark() ? "dark" : "light")) === "dark";
    if (icon) icon.className = isDark ? "bi bi-moon-stars" : "bi bi-sun";
    if (label) label.textContent = isDark ? "Oscuro" : "Claro";
  }

  // Init
  document.addEventListener("DOMContentLoaded", () => {
    const saved = getCurrentTheme();
    if (saved) applyTheme(saved);
    else applyTheme(null); // que mande el SO si no hay preferencia

    const toggle = document.querySelector('[data-action="toggle-theme"]');
    if (toggle) toggle.addEventListener("click", toggleTheme);
  });
})();
