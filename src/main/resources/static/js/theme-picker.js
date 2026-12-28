(() => {
    const STORAGE_KEY = 'aaddellius_bg_theme';
    const ALLOWED_THEMES = new Set(['default', 'brushed-titanium', 'dark-gunmetal', 'anodized-steel']);

    function applyTheme(theme) {
        const safeTheme = ALLOWED_THEMES.has(theme) ? theme : 'default';
        document.body.setAttribute('data-bg-theme', safeTheme);
        const select = document.getElementById('bg-theme-select');
        if (select && select.value !== safeTheme) {
            select.value = safeTheme;
        }
    }

    document.addEventListener('DOMContentLoaded', () => {
        let saved = 'default';
        try {
            saved = localStorage.getItem(STORAGE_KEY) || 'default';
        } catch (e) {
            saved = 'default';
        }
        applyTheme(saved);

        const select = document.getElementById('bg-theme-select');
        if (select) {
            select.addEventListener('change', (event) => {
                const chosen = event.target.value;
                applyTheme(chosen);
                try {
                    localStorage.setItem(STORAGE_KEY, chosen);
                } catch (e) {
                    // Ignore storage quota / privacy mode errors
                }
            });
        }
    });
})();
