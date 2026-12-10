/*
 * Modales de confirmation (component/utils/modaleConfirmation).
 * Un élément portant data-modale-ouvrir="<id du dialog>" ouvre la modale et y écrit :
 *   data-modale-action  : URL du formulaire POST (obligatoire)
 *   data-modale-titre   : titre (facultatif)
 *   data-modale-message : message (facultatif)
 * « Annuler » (data-modale-fermer), la touche Échap ou un clic à côté de la boîte ferment la modale.
 */
(function () {
    'use strict';

    document.addEventListener('click', function (evenement) {
        var declencheur = evenement.target.closest('[data-modale-ouvrir]');
        if (declencheur) {
            var modale = document.getElementById(declencheur.dataset.modaleOuvrir);
            if (!modale || typeof modale.showModal !== 'function') {
                return;
            }
            var formulaire = modale.querySelector('[data-modale-formulaire]');
            var titre = modale.querySelector('[data-modale-titre]');
            var message = modale.querySelector('[data-modale-message]');
            if (formulaire && declencheur.dataset.modaleAction) {
                formulaire.action = declencheur.dataset.modaleAction;
            }
            if (titre && declencheur.dataset.modaleTitre) {
                titre.textContent = declencheur.dataset.modaleTitre;
            }
            if (message && declencheur.dataset.modaleMessage) {
                message.textContent = declencheur.dataset.modaleMessage;
            }
            modale.declencheur = declencheur;     /* pour rendre le focus à la fermeture */
            modale.showModal();
            return;
        }

        var fermer = evenement.target.closest('[data-modale-fermer]');
        if (fermer) {
            fermer.closest('dialog').close();
            return;
        }

        /* Clic sur le fond (le <dialog> lui-même, hors de la boîte) : fermeture */
        if (evenement.target.matches('dialog.modale[open]')) {
            evenement.target.close();
        }
    });

    /* À la fermeture, le focus revient sur le bouton qui a ouvert la modale */
    document.addEventListener('close', function (evenement) {
        var modale = evenement.target;
        if (modale.matches && modale.matches('dialog.modale') && modale.declencheur) {
            modale.declencheur.focus();
            modale.declencheur = null;
        }
    }, true);
})();
