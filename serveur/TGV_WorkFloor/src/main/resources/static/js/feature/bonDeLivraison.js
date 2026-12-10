// Page Bons de livraison : le bouton « Imprimer le bon » lance l'impression de la fiche.
// La mise en page d'impression (seul le panneau de détail reste visible) est dans
// static/css/feature/bonDeLivraison.css, section « Impression du bon ».
(() => {
    const CLASSE_BOUTON = 'detail-bon__imprimer';

    document.addEventListener('click', event => {
        if (!event.target.closest(`.${CLASSE_BOUTON}`)) {
            return;
        }
        window.print();
    });
})();
