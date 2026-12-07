/*
 * Carte d'un itinéraire (component/utils/carteItineraire) : lit la liste ordonnée des points
 * (data-lat, data-lon, data-type, data-numero) et dessine la carte Leaflet / OpenStreetMap,
 * cadrée sur les points de l'itinéraire (départ, arrêts, retour).
 * Sans Leaflet (bibliothèque non chargée, hors ligne), la liste des points reste affichée.
 */
(function () {
    'use strict';

    /* Marge autour de l'itinéraire et zoom maximal du cadrage (au-delà : quelques rues seulement) */
    var MARGE = [32, 32];
    var ZOOM_MAX_CADRAGE = 14;

    function icone(classe, texte) {
        return L.divIcon({
            className: '',
            html: '<span class="' + classe + '">' + (texte || '') + '</span>',
            iconSize: [26, 26],
            iconAnchor: [13, 13]
        });
    }

    /* Points de la liste : départ (atelier) et arrêts dans l'ordre */
    function lirePoints(conteneur) {
        var depart = null;
        var arrets = [];
        conteneur.querySelectorAll('.carte-itineraire__points li').forEach(function (li) {
            var point = {
                lat: parseFloat(li.dataset.lat),
                lon: parseFloat(li.dataset.lon),
                numero: li.dataset.numero,
                libelle: li.textContent.trim()
            };
            if (isNaN(point.lat) || isNaN(point.lon)) {
                return;
            }
            if (li.dataset.type === 'depart') {
                depart = point;
            } else {
                arrets.push(point);
            }
        });
        return {depart: depart, arrets: arrets};
    }

    function creerCarte(fond, points) {
        var carte = L.map(fond, {scrollWheelZoom: false, attributionControl: true});
        carte.attributionControl.setPrefix('Leaflet');
        L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
            maxZoom: 18,
            attribution: '© contributeurs OpenStreetMap'
        }).addTo(carte);

        /* Trajet : atelier → arrêts dans l'ordre → retour à l'atelier */
        var trace = [];
        if (points.depart) {
            trace.push([points.depart.lat, points.depart.lon]);
        }
        points.arrets.forEach(function (a) {
            trace.push([a.lat, a.lon]);
        });
        if (points.depart) {
            trace.push([points.depart.lat, points.depart.lon]);
        }
        L.polyline(trace, {color: '#1E3A5F', weight: 3, opacity: .9}).addTo(carte);

        points.arrets.forEach(function (a) {
            L.marker([a.lat, a.lon], {icon: icone('carte-itineraire__arret', a.numero), title: a.libelle})
                .addTo(carte);
        });
        if (points.depart) {
            L.marker([points.depart.lat, points.depart.lon],
                {icon: icone('carte-itineraire__depart'), title: points.depart.libelle, zIndexOffset: 1000})
                .addTo(carte);
        }

        var limites = L.latLngBounds(trace);
        var cadrer = function () {
            carte.invalidateSize({animate: false});
            carte.fitBounds(limites, {padding: MARGE, maxZoom: ZOOM_MAX_CADRAGE, animate: false});
        };
        cadrer();
        return cadrer;
    }

    function dessiner(conteneur) {
        if (conteneur.dataset.carteInitialisee) {
            return;
        }
        var fond = conteneur.querySelector('.carte-itineraire__fond');
        var points = lirePoints(conteneur);
        if (!fond || (!points.depart && points.arrets.length === 0)) {
            return;
        }
        conteneur.dataset.carteInitialisee = 'true';

        /* Afficher la zone, puis ne créer la carte qu'une fois qu'elle a une taille : Leaflet cadre
           l'itinéraire d'après la taille de son conteneur ; créée dans une zone de 0 × 0, elle serait
           zoomée au maximum sur un coin. */
        conteneur.classList.add('carte-itineraire--active');

        var cadrer = null;
        var miseEnPlace = function () {
            if (fond.clientWidth === 0 || fond.clientHeight === 0) {
                return;                               /* pas encore de taille : on attend le prochain changement */
            }
            if (cadrer === null) {
                cadrer = creerCarte(fond, points);
            } else {
                cadrer();                             /* zone redimensionnée : recadrer sur l'itinéraire */
            }
        };

        if (typeof ResizeObserver !== 'undefined') {
            new ResizeObserver(miseEnPlace).observe(fond);
        }
        miseEnPlace();
        /* Feuilles de style chargées après le script (Leaflet, page) : recadrer une fois la page complète */
        window.addEventListener('load', miseEnPlace);
    }

    function initialiser() {
        if (typeof L === 'undefined') {
            return;                                   /* Leaflet absent : la liste des points reste visible */
        }
        document.querySelectorAll('[data-carte-itineraire]').forEach(dessiner);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initialiser);
    } else {
        initialiser();
    }
})();
