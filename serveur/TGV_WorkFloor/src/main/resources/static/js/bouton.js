// Composant bouton : onde qui s'agrandit depuis le point de clic (styles dans static/css/bouton.css).
(() => {
    function lancerOnde(bouton, x, y) {
        const rect = bouton.getBoundingClientRect();
        // Diamètre suffisant pour couvrir le coin le plus éloigné du point de départ
        const diametre = 2 * Math.hypot(Math.max(x, rect.width - x), Math.max(y, rect.height - y));
        const onde = document.createElement('span');
        onde.className = 'btn__onde';
        onde.style.width = onde.style.height = `${diametre}px`;
        onde.style.left = `${x - diametre / 2}px`;
        onde.style.top = `${y - diametre / 2}px`;
        onde.addEventListener('animationend', () => onde.remove());
        bouton.appendChild(onde);
    }

    // Souris et tactile : l'onde part du point touché
    document.addEventListener('pointerdown', event => {
        const bouton = event.target.closest('.btn');
        if (!bouton || bouton.disabled || event.button !== 0) {
            return;
        }
        const rect = bouton.getBoundingClientRect();
        lancerOnde(bouton, event.clientX - rect.left, event.clientY - rect.top);
    });

    // Clavier (Entrée / Espace) : l'onde part du centre
    document.addEventListener('click', event => {
        const bouton = event.target.closest('.btn');
        if (!bouton || bouton.disabled || event.detail !== 0) {
            return;
        }
        const rect = bouton.getBoundingClientRect();
        lancerOnde(bouton, rect.width / 2, rect.height / 2);
    });
})();
