(function () {
  function init() {
    const panel = document.getElementById('alertsPanel');
    const body = document.getElementById('alertsPanelBody');
    const toggles = document.querySelectorAll('[data-alerts-toggle]');
    const badges = document.querySelectorAll('[data-alerts-badge]');
    if (!panel || !body) return;

    let activeTrigger = null;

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

    function positionPanel(trigger) {
      if (window.matchMedia('(max-width: 720px)').matches || !trigger) {
        panel.style.top = '';
        panel.style.left = '';
        panel.style.right = '';
        return;
      }

      const rect = trigger.getBoundingClientRect();
      const panelWidth = panel.offsetWidth || 380;
      const left = Math.min(
        Math.max(8, rect.right - panelWidth),
        window.innerWidth - panelWidth - 8
      );
      const arrowLeft = Math.min(
        Math.max(18, rect.left + rect.width / 2 - left),
        panelWidth - 18
      );

      panel.style.top = Math.round(rect.bottom + 12) + 'px';
      panel.style.left = Math.round(left) + 'px';
      panel.style.right = 'auto';
      panel.style.setProperty('--arrow-left', Math.round(arrowLeft) + 'px');
    }

    function open(trigger) {
      activeTrigger = trigger;
      panel.hidden = false;
      toggles.forEach((toggle) => toggle.setAttribute('aria-expanded', 'true'));
      positionPanel(trigger);
      load();
    }

    function close() {
      panel.hidden = true;
      activeTrigger = null;
      toggles.forEach((toggle) => toggle.setAttribute('aria-expanded', 'false'));
    }

    toggles.forEach((toggle) => {
      toggle.addEventListener('click', () => panel.hidden ? open(toggle) : close());
    });

    document.addEventListener('click', (event) => {
      if (panel.hidden) return;
      if (event.target.closest('#alertsPanel') || event.target.closest('[data-alerts-toggle]')) return;
      close();
    });

    document.addEventListener('keydown', (event) => {
      if (event.key === 'Escape' && !panel.hidden) close();
    });

    window.addEventListener('resize', () => {
      if (!panel.hidden && activeTrigger) positionPanel(activeTrigger);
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
