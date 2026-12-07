// Autocomplétion d'adresse avec l'API Adresse de la Base Adresse Nationale (BAN),
// opérée par l'IGN sur la Géoplateforme : https://data.geopf.fr/geocodage/search
//
// Activation : sur un <form>, indiquer les id des champs à relier.
//   data-adresse-champ="adresseNumeroVoie"   champ saisi (numéro et voie)        obligatoire
//   data-adresse-code-postal="codePostal"     rempli au choix d'une suggestion   facultatif
//   data-adresse-ville="ville"                rempli au choix d'une suggestion   facultatif
//   data-adresse-lat / data-adresse-lon       position qui favorise les résultats proches (facultatif)
// Styles : static/css/component/utils/adresseAutocompletion.css
(() => {
    const API = 'https://data.geopf.fr/geocodage/search';
    const LONGUEUR_MIN = 3;
    const DELAI_MS = 250;
    const NB_SUGGESTIONS = 5;
    let compteur = 0;

    function activer(formulaire) {
        const champ = document.getElementById(formulaire.dataset.adresseChamp);
        if (!champ) {
            return;
        }
        const codePostal = document.getElementById(formulaire.dataset.adresseCodePostal);
        const ville = document.getElementById(formulaire.dataset.adresseVille);
        const conteneur = champ.closest('.champ') || champ.parentElement;
        const idListe = 'adresse-suggestions-' + (++compteur);

        const liste = document.createElement('ul');
        liste.id = idListe;
        liste.className = 'adresse-suggestions';
        liste.setAttribute('role', 'listbox');
        liste.hidden = true;
        conteneur.classList.add('adresse-autocompletion');
        conteneur.appendChild(liste);

        champ.setAttribute('autocomplete', 'off');   // pas de suggestions du navigateur par-dessus
        champ.setAttribute('role', 'combobox');
        champ.setAttribute('aria-autocomplete', 'list');
        champ.setAttribute('aria-controls', idListe);
        champ.setAttribute('aria-expanded', 'false');

        let suggestions = [];
        let active = -1;
        let minuteur = null;
        let requete = null;

        function fermer() {
            liste.hidden = true;
            liste.replaceChildren();
            suggestions = [];
            active = -1;
            champ.setAttribute('aria-expanded', 'false');
            champ.removeAttribute('aria-activedescendant');
        }

        function surligner(index) {
            active = index;
            [...liste.children].forEach((li, i) => li.setAttribute('aria-selected', String(i === index)));
            if (index >= 0) {
                champ.setAttribute('aria-activedescendant', liste.children[index].id);
                liste.children[index].scrollIntoView({ block: 'nearest' });
            } else {
                champ.removeAttribute('aria-activedescendant');
            }
        }

        function choisir(index) {
            const p = suggestions[index].properties;
            // Rue sans numéro trouvé : on garde le numéro déjà tapé (« 12 » + « Rue des Forges »)
            const numero = (champ.value.match(/^\s*(\d+\s*(bis|ter|quater)?)\b/i) || [])[1];
            champ.value = p.type === 'street' && numero ? `${numero.trim()} ${p.name}` : p.name;
            if (codePostal && p.postcode) codePostal.value = p.postcode;
            if (ville && p.city) ville.value = p.city;
            [champ, codePostal, ville].forEach(c => c && c.dispatchEvent(new Event('change', { bubbles: true })));
            fermer();
            champ.focus();
        }

        function afficher(features) {
            suggestions = features;
            liste.replaceChildren(...features.map((f, i) => {
                const li = document.createElement('li');
                li.id = `${idListe}-${i}`;
                li.className = 'adresse-suggestions__element';
                li.setAttribute('role', 'option');
                li.setAttribute('aria-selected', 'false');
                const voie = document.createElement('span');
                voie.className = 'adresse-suggestions__voie';
                voie.textContent = f.properties.name;
                const commune = document.createElement('span');
                commune.className = 'adresse-suggestions__commune';
                commune.textContent = `${f.properties.postcode || ''} ${f.properties.city || ''}`.trim();
                li.append(voie, commune);
                // mousedown plutôt que click : se déclenche avant la perte de focus du champ
                li.addEventListener('mousedown', e => { e.preventDefault(); choisir(i); });
                return li;
            }));
            liste.style.top = `${champ.offsetTop + champ.offsetHeight + 4}px`;
            liste.hidden = features.length === 0;
            champ.setAttribute('aria-expanded', String(features.length > 0));
            active = -1;
        }

        async function rechercher(texte) {
            if (requete) requete.abort();
            requete = new AbortController();
            const parametres = new URLSearchParams({ q: texte, autocomplete: '1', index: 'address', limit: String(NB_SUGGESTIONS) });
            if (formulaire.dataset.adresseLat && formulaire.dataset.adresseLon) {
                parametres.set('lat', formulaire.dataset.adresseLat);
                parametres.set('lon', formulaire.dataset.adresseLon);
            }
            try {
                const reponse = await fetch(`${API}?${parametres}`, { signal: requete.signal });
                if (!reponse.ok) return fermer();
                const donnees = await reponse.json();
                afficher((donnees.features || []).filter(f => f.properties && f.properties.name));
            } catch (e) {
                if (e.name !== 'AbortError') fermer();   // API indisponible : la saisie libre reste possible
            }
        }

        champ.addEventListener('input', () => {
            clearTimeout(minuteur);
            const texte = champ.value.trim();
            const recherche = [texte, codePostal && codePostal.value, ville && ville.value].filter(Boolean).join(' ');
            if (texte.length < LONGUEUR_MIN) return fermer();
            minuteur = setTimeout(() => rechercher(recherche), DELAI_MS);
        });

        champ.addEventListener('keydown', e => {
            if (liste.hidden) return;
            if (e.key === 'ArrowDown') { e.preventDefault(); surligner((active + 1) % suggestions.length); }
            else if (e.key === 'ArrowUp') { e.preventDefault(); surligner((active - 1 + suggestions.length) % suggestions.length); }
            else if (e.key === 'Enter' && active >= 0) { e.preventDefault(); choisir(active); }
            else if (e.key === 'Escape') { fermer(); }
        });

        champ.addEventListener('blur', () => setTimeout(fermer, 100));
    }

    document.querySelectorAll('form[data-adresse-champ]').forEach(activer);
})();
