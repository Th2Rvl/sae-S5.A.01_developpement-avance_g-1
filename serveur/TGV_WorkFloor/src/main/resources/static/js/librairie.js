// Librairie de composants : surligne dans le volet de gauche la variante affichée.
(() => {
    const liens = document.querySelectorAll('.librairie-menu__lien');

    function mettreAJour() {
        const cible = location.hash || (liens[0] && liens[0].getAttribute('href'));
        liens.forEach(lien => {
            const actif = lien.getAttribute('href') === cible;
            lien.classList.toggle('librairie-menu__lien--actif', actif);
            if (actif) {
                // déplie le composant et le groupe qui contiennent la variante affichée
                for (let d = lien.closest('details'); d; d = d.parentElement.closest('details')) {
                    d.open = true;
                }
                lien.setAttribute('aria-current', 'page');
            } else {
                lien.removeAttribute('aria-current');
            }
        });
    }

    window.addEventListener('hashchange', mettreAJour);
    mettreAJour();
})();
