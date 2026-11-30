// Bouton afficher / masquer des champs passwordInput (templates/component/utils/input/passwordInput.html).
// Le bouton est caché dans le HTML : il n'apparaît que si ce script s'exécute.
document.querySelectorAll('[data-password-input]').forEach((composant) => {
    const champ = composant.querySelector('input');
    const bouton = composant.querySelector('[data-password-toggle]');

    bouton.hidden = false;
    bouton.addEventListener('click', () => {
        const visible = champ.type === 'password';
        champ.type = visible ? 'text' : 'password';
        bouton.setAttribute('aria-pressed', String(visible));
        bouton.setAttribute('aria-label', visible ? 'Masquer le mot de passe' : 'Afficher le mot de passe');
    });
});
