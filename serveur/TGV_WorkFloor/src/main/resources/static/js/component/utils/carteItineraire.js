/*
 * Carte d'un itinéraire (component/utils/carteItineraire) : lit la liste ordonnée des points
 * (data-lat, data-lon, data-type, data-numero) et dessine la carte Leaflet / OpenStreetMap,
 * cadrée sur les points de l'itinéraire (départ, arrêts, retour).
 *
 * Le trajet suit les routes : il est demandé au service de calcul d'itinéraire de la Géoplateforme IGN
 * (data.geopf.fr, réseau routier BD TOPO, sans clé). En attendant sa réponse, ou s'il ne répond pas,
 * les points sont reliés en pointillés, en ligne droite. data-trace="direct" sur le conteneur garde les
 * lignes droites (sans appel au service).
 *
 * Survol d'une étape : le trajet qui part de cette étape (étape 1 → étape 2, dernier arrêt → atelier)
 * passe en orange. Une étape se survole sur la carte (son marqueur) ou dans la page : tout élément portant
 * data-etape-carte="<n>" (ex. une ligne du tableau des arrêts) désigne la n-ième étape (0 = départ de
 * l'atelier, 1 = premier arrêt…). Le marqueur et les éléments de la page de cette étape sont mis en valeur
 * (classe etape-survolee).
 * Sans Leaflet (bibliothèque non chargée, hors ligne), la liste des points reste affichée.
 */
(function () {
    'use strict';

    /* Marge autour de l'itinéraire et zoom maximal du cadrage (au-delà : quelques rues seulement) */
    var MARGE = [32, 32];
    var ZOOM_MAX_CADRAGE = 14;

    var SERVICE_ITINERAIRE = 'https://data.geopf.fr/navigation/itineraire';
    var STYLE_TRACE = {color: '#1E3A5F', weight: 4, opacity: .9};
    var STYLE_PROVISOIRE = {color: '#1E3A5F', weight: 2, opacity: .6, dashArray: '6 6'};
    var STYLE_SURBRILLANCE = {color: '#F28C28', weight: 6, opacity: 1};

    /* Cartes de la page, pour relier le survol des lignes du tableau aux trajets de la carte */
    var cartes = [];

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

    /** « lon,lat » attendu par le service d'itinéraire. */
    function lonLat(point) {
        return point[1] + ',' + point[0];
    }

    /**
     * Trajet par les routes, du premier au dernier point en passant par les autres dans l'ordre.
     * Renvoie une promesse de { tracé : points [lat, lon], portions : fin de chaque trajet [lat, lon] }.
     */
    function demanderTraceRoutier(trace) {
        var parametres = new URLSearchParams({
            resource: 'bdtopo-osrm',
            profile: 'car',
            optimization: 'fastest',
            start: lonLat(trace[0]),
            end: lonLat(trace[trace.length - 1]),
            geometryFormat: 'geojson',
            getSteps: 'false',
            getBbox: 'false',
            distanceUnit: 'kilometer'
        });
        if (trace.length > 2) {
            parametres.set('intermediates', trace.slice(1, -1).map(lonLat).join('|'));
        }
        return fetch(SERVICE_ITINERAIRE + '?' + parametres.toString())
            .then(function (reponse) {
                if (!reponse.ok) {
                    throw new Error('Service d’itinéraire : HTTP ' + reponse.status);
                }
                return reponse.json();
            })
            .then(function (resultat) {
                var coordonnees = resultat.geometry && resultat.geometry.coordinates;
                if (!Array.isArray(coordonnees) || coordonnees.length < 2) {
                    throw new Error('Service d’itinéraire : tracé absent de la réponse');
                }
                return {
                    trace: coordonnees.map(function (c) {
                        return [c[1], c[0]];                 /* GeoJSON : [lon, lat] → Leaflet : [lat, lon] */
                    }),
                    portions: (resultat.portions || []).map(function (p) {
                        var fin = String(p.end).split(',');  /* « lon,lat » */
                        return [parseFloat(fin[1]), parseFloat(fin[0])];
                    })
                };
            });
    }

    /** Trajets en ligne droite : un tronçon par paire de points consécutifs. */
    function tronconsDirects(trace) {
        var troncons = [];
        for (var i = 0; i < trace.length - 1; i++) {
            troncons.push([trace[i], trace[i + 1]]);
        }
        return troncons;
    }

    /**
     * Découpe le tracé routier en un tronçon par trajet : on cherche, dans l'ordre, le point du tracé le plus
     * proche de la fin de chaque portion renvoyée par le service. Si le nombre de portions ne correspond pas
     * au nombre de trajets, renvoie null (les trajets restent en ligne droite pour la surbrillance).
     */
    function decouper(traceRoutier, portions, nbTrajets) {
        if (portions.length !== nbTrajets) {
            return null;
        }
        var troncons = [];
        var debut = 0;
        portions.forEach(function (fin, k) {
            var indexFin = traceRoutier.length - 1;
            if (k < portions.length - 1) {
                var meilleure = Infinity;
                for (var i = debut; i < traceRoutier.length; i++) {
                    var dLat = traceRoutier[i][0] - fin[0];
                    var dLon = traceRoutier[i][1] - fin[1];
                    var ecart = dLat * dLat + dLon * dLon;
                    if (ecart < meilleure) {
                        meilleure = ecart;
                        indexFin = i;
                    }
                }
            }
            troncons.push(traceRoutier.slice(debut, indexFin + 1));
            debut = indexFin;
        });
        return troncons;
    }

    function creerCarte(fond, points, traceDirect) {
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
        /* Lignes droites (pointillés) en attendant le tracé routier, ou définitives en mode direct */
        var ligne = L.polyline(trace, traceDirect ? STYLE_TRACE : STYLE_PROVISOIRE).addTo(carte);

        /* Un tronçon par trajet : le n-ième part de la n-ième étape (0 = départ de l'atelier) */
        var troncons = tronconsDirects(trace);
        var marqueurs = [];                           /* marqueurs[n] : marqueur de la n-ième étape */
        var surbrillance = null;
        var decalage = points.depart ? 1 : 0;         /* étape n = trace[n] ; sans départ, le 1er arrêt est l'étape 1 */

        function surligner(etape) {
            effacer();
            var troncon = troncons[etape - 1 + decalage];
            if (troncon) {
                surbrillance = L.polyline(troncon, STYLE_SURBRILLANCE).addTo(carte);
            }
            if (marqueurs[etape]) {
                marqueurs[etape].getElement().firstChild.classList.add('etape-survolee');
            }
            document.querySelectorAll('[data-etape-carte="' + etape + '"]').forEach(function (element) {
                element.classList.add('etape-survolee');
            });
        }

        function effacer() {
            if (surbrillance) {
                carte.removeLayer(surbrillance);
                surbrillance = null;
            }
            document.querySelectorAll('.etape-survolee').forEach(function (element) {
                element.classList.remove('etape-survolee');
            });
        }

        function suivreSurvol(marqueur, etape) {
            marqueurs[etape] = marqueur;
            marqueur.on('mouseover', function () {
                surligner(etape);
            });
            marqueur.on('mouseout', effacer);
        }

        points.arrets.forEach(function (a, i) {
            var marqueur = L.marker([a.lat, a.lon], {icon: icone('carte-itineraire__arret', a.numero), title: a.libelle})
                .addTo(carte);
            suivreSurvol(marqueur, i + 1);
        });
        if (points.depart) {
            var marqueurDepart = L.marker([points.depart.lat, points.depart.lon],
                {icon: icone('carte-itineraire__depart'), title: points.depart.libelle, zIndexOffset: 1000})
                .addTo(carte);
            suivreSurvol(marqueurDepart, 0);
        }
        cartes.push({surligner: surligner, effacer: effacer});

        var limites = L.latLngBounds(trace);
        var cadrer = function () {
            carte.invalidateSize({animate: false});
            carte.fitBounds(limites, {padding: MARGE, maxZoom: ZOOM_MAX_CADRAGE, animate: false});
        };
        cadrer();

        if (!traceDirect && trace.length >= 2) {
            demanderTraceRoutier(trace)
                .then(function (itineraire) {
                    carte.removeLayer(ligne);
                    ligne = L.polyline(itineraire.trace, STYLE_TRACE).addTo(carte);
                    ligne.bringToBack();                     /* les marqueurs restent au-dessus du tracé */
                    troncons = decouper(itineraire.trace, itineraire.portions, trace.length - 1) || troncons;
                    limites = ligne.getBounds().extend(L.latLngBounds(trace));
                    cadrer();
                })
                .catch(function (erreur) {
                    /* Service indisponible : on garde les lignes droites, en trait plein */
                    ligne.setStyle(STYLE_TRACE);
                    if (window.console) {
                        console.warn('Carte d’itinéraire : tracé routier indisponible, lignes droites affichées.', erreur);
                    }
                });
        }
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
                cadrer = creerCarte(fond, points, conteneur.dataset.trace === 'direct');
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

        /* Survol d'un élément de la page lié à une étape (ex. ligne du tableau des arrêts) */
        var survole = null;
        document.addEventListener('mouseover', function (evenement) {
            var element = evenement.target.closest('[data-etape-carte]');
            if (element === survole) {
                return;
            }
            survole = element;
            cartes.forEach(function (c) {
                if (element) {
                    c.surligner(parseInt(element.dataset.etapeCarte, 10));
                } else {
                    c.effacer();
                }
            });
        });
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', initialiser);
    } else {
        initialiser();
    }
})();
