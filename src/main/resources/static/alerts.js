(function () {
  function init() {
    const panel = document.getElementById('alertsPanel');
    const body = document.getElementById('alertsPanelBody');
    const toggles = document.querySelectorAll('[data-alerts-toggle]');
    const badges = document.querySelectorAll('[data-alerts-badge]');
    if (!panel || !body) return;

    async function load() {
      try {
        const response = await fetch('/alerts/panel', {
          headers: { 'X-Requested-With': 'fetch' }
        });
        if (!response.ok) return;
        body.innerHTML = await response.text();
        if (window.lucide) lucide.createIcons();
      } catch (error) {
        console.error('Could not load alerts:', error);
      }
    }

    function updateBadges(count) {
      badges.forEach((badge) => {
        badge.hidden = count <= 0;
        badge.textContent = count > 99 ? '99+' : String(count);
      });
    }

    async function loadCount() {
      try {
        const response = await fetch('/alerts/count', {
          headers: { 'X-Requested-With': 'fetch' }
        });
        if (!response.ok) return;
        const data = await response.json();
        updateBadges(Number(data.count) || 0);
      } catch (error) {
        console.error('Could not load alert count:', error);
      }
    }

    function open() {
      panel.hidden = false;
      toggles.forEach((toggle) => toggle.setAttribute('aria-expanded', 'true'));
      load();
    }

    function close() {
      panel.hidden = true;
      toggles.forEach((toggle) => toggle.setAttribute('aria-expanded', 'false'));
    }

    toggles.forEach((toggle) => {
      toggle.addEventListener('click', () => panel.hidden ? open() : close());
    });

    document.addEventListener('click', (event) => {
      if (panel.hidden) return;
      if (event.target.closest('#alertsPanel') || event.target.closest('[data-alerts-toggle]')) return;
      close();
    });

    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape' && !panel.hidden) close();
    });

    body.addEventListener('click', function (event) {
      if (event.target.closest('a, button, form, input')) return;
      const card = event.target.closest('[data-alert-href]');
      if (!card) return;
      const href = card.dataset.alertHref;
      if (href) window.location.href = href;
    });

    body.addEventListener('submit', async function (event) {
      const form = event.target.closest('form.js-delete-alert');
      if (!form) return;
      event.preventDefault();
      try {
        const response = await fetch(form.action, {
          method: 'POST',
          body: new URLSearchParams(new FormData(form)),
          headers: { 'X-Requested-With': 'fetch' }
        });
        if (response.ok) {
          await load();
          await loadCount();
        }
      } catch (error) {
        console.error('Could not delete alert:', error);
      }
    });

    loadCount();
  }

  document.addEventListener('DOMContentLoaded', init);
})();
