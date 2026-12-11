// Page Préparer la livraison (feature/commandes/preparation.html) : mise à jour sans rechargement.
//  - Chaque envoi du formulaire (cocher une commande, Emballer, Retirer, Retirer le colis, Valider) part
//    en arrière-plan (fetch). Le serveur répond comme d'habitude par une redirection ; si elle mène à la
//    préparation, la page reçue remplace le formulaire et la zone de message, sans recharger la page.
//    « Valider la préparation » est envoyé normalement : la page change (liste des commandes) et le
//    message flash doit être lu par cette page, pas par fetch.
//  - Cocher ou décocher une commande envoie aussitôt le formulaire (action=actualiser) ; le bouton
//    « Mettre à jour les colis », utile sans JavaScript, est alors masqué.
//  - En cas d'échec réseau, le formulaire est envoyé normalement.
(() => {
    const FORMULAIRE = 'form[data-envoi-auto]';
    const ZONE_MESSAGE = '[data-zone-message]';
    const ZONES_DEFILEMENT = ['.commandes-pretes__defilement', '.colis-camion__defilement'];
    let envoiEnCours = null;

    const page = document.querySelector('.preparation');
    if (page) {
        page.classList.add('preparation--dynamique');
    }

    document.addEventListener('change', event => {
        const caseCommande = event.target.closest(`${FORMULAIRE} input[type="checkbox"][name="commandes"]`);
        if (!caseCommande) {
            return;
        }
        const formulaire = caseCommande.form;
        formulaire.requestSubmit(formulaire.querySelector('button[name="action"][value="actualiser"]'));
    });

    document.addEventListener('submit', async event => {
        const formulaire = event.target.closest(FORMULAIRE);
        if (!formulaire || event.submitter?.value === 'valider') {
            return;
        }
        event.preventDefault();

        // getAttribute : les boutons s'appellent name="action", donc formulaire.action désigne ces boutons
        const adresse = new URL(formulaire.getAttribute('action'), window.location.href);
        const donnees = new FormData(formulaire, event.submitter);
        if (envoiEnCours) {
            envoiEnCours.abort();          // seul le dernier envoi compte (cases cochées rapidement)
        }
        envoiEnCours = new AbortController();
        formulaire.setAttribute('aria-busy', 'true');
        try {
            const reponse = await fetch(adresse, {
                method: 'POST',
                body: new URLSearchParams(donnees),
                signal: envoiEnCours.signal
            });
            if (!reponse.ok) {
                throw new Error(`HTTP ${reponse.status}`);
            }
            if (new URL(reponse.url).pathname !== adresse.pathname) {
                window.location.assign(reponse.url);
                return;
            }
            remplacer(formulaire, new DOMParser().parseFromString(await reponse.text(), 'text/html'));
        } catch (erreur) {
            if (erreur.name !== 'AbortError') {
                HTMLFormElement.prototype.submit.call(formulaire);   // repli : envoi classique
            }
        } finally {
            formulaire.removeAttribute('aria-busy');
        }
    });

    /** Remplace le formulaire et la zone de message par ceux de la page reçue, en gardant les défilements et le focus. */
    function remplacer(formulaire, documentRecu) {
        const nouveauFormulaire = documentRecu.querySelector(FORMULAIRE);
        if (!nouveauFormulaire) {
            window.location.reload();
            return;
        }
        const defilements = ZONES_DEFILEMENT.map(selecteur => formulaire.querySelector(selecteur)?.scrollTop ?? 0);
        const idFocus = document.activeElement?.id;

        formulaire.innerHTML = nouveauFormulaire.innerHTML;

        const zoneMessage = document.querySelector(ZONE_MESSAGE);
        const nouvelleZone = documentRecu.querySelector(ZONE_MESSAGE);
        if (zoneMessage && nouvelleZone) {
            zoneMessage.innerHTML = nouvelleZone.innerHTML;
        }

        ZONES_DEFILEMENT.forEach((selecteur, i) => {
            const zone = formulaire.querySelector(selecteur);
            if (zone) {
                zone.scrollTop = defilements[i];
            }
        });
        if (idFocus) {
            document.getElementById(idFocus)?.focus({ preventScroll: true });
        }
    }
})();
