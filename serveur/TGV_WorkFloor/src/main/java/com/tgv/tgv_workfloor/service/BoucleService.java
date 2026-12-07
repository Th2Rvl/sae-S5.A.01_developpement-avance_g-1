package com.tgv.tgv_workfloor.service;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.tgv.tgv_workfloor.dto.BouclesVue;
import com.tgv.tgv_workfloor.exception.BoucleIntrouvableException;
import com.tgv.tgv_workfloor.model.Atelier;
import com.tgv.tgv_workfloor.model.Etape;
import com.tgv.tgv_workfloor.model.Tournee;
import com.tgv.tgv_workfloor.model.enums.AlgorithmeTournee;
import com.tgv.tgv_workfloor.model.enums.StatutTournee;
import com.tgv.tgv_workfloor.model.enums.TypeEtape;
import com.tgv.tgv_workfloor.repository.ColisRepository;
import com.tgv.tgv_workfloor.repository.EtapeRepository;
import com.tgv.tgv_workfloor.repository.ExemplaireRepository;
import com.tgv.tgv_workfloor.repository.NombreParIdentifiant;
import com.tgv.tgv_workfloor.repository.TourneeRepository;

/**
 * Page Boucles de livraison (maquette A9) : tournées enregistrées en base, leurs arrêts (ETAPE),
 * leurs colis et le poids transporté.
 *
 * <p>La base ne conserve que la distance totale de chaque tournée (TOURNEE.distance_km), pas celle de chaque
 * trajet. Les trajets du tableau sont donc estimés : distance à vol d'oiseau entre deux points, ramenée au
 * prorata pour que leur somme soit égale à la distance totale enregistrée. Si une position manque (client
 * pas encore géolocalisé), les trajets ne sont pas affichés.
 */
@Service
@Transactional(readOnly = true)
public class BoucleService {

    private static final Locale FR = Locale.FRENCH;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FR);
    private static final String INCONNU = "—";

    /** Rayon moyen de la Terre (km), pour les distances à vol d'oiseau. */
    private static final double RAYON_TERRE_KM = 6371.0;

    private final TourneeRepository tourneeRepository;
    private final EtapeRepository etapeRepository;
    private final ColisRepository colisRepository;
    private final ExemplaireRepository exemplaireRepository;

    public BoucleService(TourneeRepository tourneeRepository, EtapeRepository etapeRepository,
                         ColisRepository colisRepository, ExemplaireRepository exemplaireRepository) {
        this.tourneeRepository = tourneeRepository;
        this.etapeRepository = etapeRepository;
        this.colisRepository = colisRepository;
        this.exemplaireRepository = exemplaireRepository;
    }

    /**
     * Page des boucles : toutes les tournées (la plus récente d'abord) et le détail de la tournée choisie.
     * @param id tournée à afficher ; null = la tournée en cours, ou à défaut la plus récente
     * @throws BoucleIntrouvableException si id ne correspond à aucune tournée (404)
     */
    public BouclesVue page(Integer id) {
        List<Tournee> tournees = tourneeRepository.findAllByOrderByDateTourneeDescIdDesc();
        Tournee choisie = id != null
                ? tourneeRepository.findAvecAtelierById(id).orElseThrow(() -> new BoucleIntrouvableException(id))
                : tournees.stream().filter(t -> t.getStatut() == StatutTournee.EN_COURS).findFirst()
                        .orElse(tournees.isEmpty() ? null : tournees.getFirst());
        if (choisie == null) {
            return new BouclesVue(List.of(), null);
        }

        Map<Integer, Long> arretsParTournee = tournees.isEmpty() ? Map.of()
                : parIdentifiant(etapeRepository.compterParTournee(tournees.stream().map(Tournee::getId).toList(),
                        TypeEtape.CLIENT));
        List<BouclesVue.Resume> resumes = tournees.stream()
                .map(t -> new BouclesVue.Resume(t.getId(), majuscule(t.getDateTournee().format(FORMAT_DATE)),
                        statut(t.getStatut()), km(t.getDistanceKm()),
                        arretsParTournee.getOrDefault(t.getId(), 0L).intValue(),
                        methode(t.getAlgorithme()).resume(), t.getId().equals(choisie.getId())))
                .toList();
        return new BouclesVue(resumes, detail(choisie));
    }

    // ---------------------------------------------------------------- Détail de la boucle choisie

    private BouclesVue.Detail detail(Tournee tournee) {
        List<Etape> etapes = etapeRepository.findByTourneeIdOrderByOrdre(tournee.getId());
        Map<Integer, Long> colisParEtape = parIdentifiant(colisRepository.compterParEtape(tournee.getId()));
        Atelier depart = tournee.getAtelierDepart();
        BouclesVue.Point pointDepart = new BouclesVue.Point(depart.getNom(), decimal(depart.getLatitude()),
                decimal(depart.getLongitude()));

        // Une étape ATELIER est un retour à l'atelier de départ (migration V5) ; la dernière est le retour de fin
        // de boucle. S'il n'est pas enregistré, la boucle revient quand même à l'atelier de départ.
        boolean retourEnregistre = !etapes.isEmpty() && etapes.getLast().getType() == TypeEtape.ATELIER;
        List<Etape> arrets = retourEnregistre ? etapes.subList(0, etapes.size() - 1) : etapes;

        // Points dans l'ordre : départ, arrêts, retour ; puis les trajets estimés entre deux points.
        List<Double[]> points = new ArrayList<>();
        points.add(new Double[] {pointDepart.lat(), pointDepart.lon()});
        arrets.forEach(e -> points.add(position(e, depart)));
        points.add(new Double[] {pointDepart.lat(), pointDepart.lon()});
        double[] trajets = trajetsEstimes(points, tournee.getDistanceKm());

        List<BouclesVue.Arret> lignes = new ArrayList<>();
        double cumul = 0;
        int numero = 0;
        for (int i = 0; i < arrets.size(); i++) {
            Etape etape = arrets.get(i);
            cumul += trajets == null ? 0 : trajets[i];
            Double[] position = points.get(i + 1);
            if (etape.getType() == TypeEtape.CLIENT) {
                numero++;
                lignes.add(new BouclesVue.Arret(numero, etape.getClient().getNom(), etape.getClient().getAdresseVille(),
                        trajet(trajets, i), cumul(trajets, cumul),
                        colisParEtape.getOrDefault(etape.getId(), 0L).intValue(), position[0], position[1]));
            } else {
                // passage intermédiaire par l'atelier (rechargement) : ligne sans numéro ni colis
                lignes.add(new BouclesVue.Arret(0, "Passage à l’atelier", ville(depart),
                        trajet(trajets, i), cumul(trajets, cumul), 0, position[0], position[1]));
            }
        }
        BouclesVue.Arret retour = null;
        if (!arrets.isEmpty()) {
            cumul += trajets == null ? 0 : trajets[arrets.size()];
            Double[] position = points.getLast();
            retour = new BouclesVue.Arret(0, "Retour atelier", ville(depart),
                    trajet(trajets, arrets.size()), cumul(trajets, cumul), 0, position[0], position[1]);
        }

        Methode methode = methode(tournee.getAlgorithme());
        return new BouclesVue.Detail(tournee.getId(), "Boucle du " + tournee.getDateTournee().format(FORMAT_DATE),
                statut(tournee.getStatut()), km(tournee.getDistanceKm()), numero,
                (int) colisRepository.countByTourneeId(tournee.getId()),
                kg(exemplaireRepository.poidsDeLaTournee(tournee.getId())),
                methode.precision(), methode.outil(), pointDepart, lignes, retour);
    }

    /**
     * Distance de chaque trajet (km) entre deux points consécutifs : à vol d'oiseau, puis ramenée au prorata
     * de la distance totale enregistrée si elle est connue.
     * @return null si une position manque (trajets non affichés)
     */
    static double[] trajetsEstimes(List<Double[]> points, BigDecimal distanceTotale) {
        if (points.stream().anyMatch(p -> p[0] == null || p[1] == null)) {
            return null;
        }
        double[] trajets = new double[points.size() - 1];
        double somme = 0;
        for (int i = 0; i < trajets.length; i++) {
            trajets[i] = volDOiseau(points.get(i), points.get(i + 1));
            somme += trajets[i];
        }
        if (distanceTotale != null && somme > 0) {
            double facteur = distanceTotale.doubleValue() / somme;
            for (int i = 0; i < trajets.length; i++) {
                trajets[i] *= facteur;
            }
        }
        return trajets;
    }

    /** Distance à vol d'oiseau (formule de haversine), en km. */
    static double volDOiseau(Double[] a, Double[] b) {
        double lat1 = Math.toRadians(a[0]);
        double lat2 = Math.toRadians(b[0]);
        double dLat = lat2 - lat1;
        double dLon = Math.toRadians(b[1] - a[1]);
        double h = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RAYON_TERRE_KM * Math.asin(Math.sqrt(h));
    }

    /** Position d'une étape : celle du client, ou celle de l'atelier de départ pour une étape ATELIER. */
    private static Double[] position(Etape etape, Atelier depart) {
        return etape.getType() == TypeEtape.CLIENT
                ? new Double[] {decimal(etape.getClient().getLatitude()), decimal(etape.getClient().getLongitude())}
                : new Double[] {decimal(depart.getLatitude()), decimal(depart.getLongitude())};
    }

    private static String trajet(double[] trajets, int index) {
        return trajets == null ? INCONNU : km(trajets[index]);
    }

    private static String cumul(double[] trajets, double cumul) {
        return trajets == null ? INCONNU : km(cumul);
    }

    // ---------------------------------------------------------------- Libellés

    /** Calcul de l'ordre des arrêts : précision et outil (chiffres de la boucle), texte de la liste. */
    private record Methode(String precision, String outil, String resume) {
    }

    private static Methode methode(AlgorithmeTournee algorithme) {
        if (algorithme == null) {
            return new Methode("Non calculée", "ordre des arrêts à calculer", "Boucle non calculée");
        }
        return switch (algorithme) {
            case MANUEL -> new Methode("Manuelle", "saisie à la main", "Saisie manuelle");
            case EXACT_MAISON -> new Methode("Exacte", "algorithme maison", "Exacte — algorithme maison");
            case EXACT_BIBLIOTHEQUE -> new Methode("Exacte", "bibliothèque", "Exacte — bibliothèque");
            case APPROCHE -> new Methode("Approchée", "algorithme maison", "Approchée — algorithme maison");
        };
    }

    /** Libellé et ton du badge de statut (mêmes libellés que le tableau de bord). */
    private static BouclesVue.Statut statut(StatutTournee statut) {
        return switch (statut) {
            case EN_PREPARATION -> new BouclesVue.Statut("En préparation", "neutre");
            case BOUCLE_VALIDEE -> new BouclesVue.Statut("Boucle validée", "info");
            case EN_COURS -> new BouclesVue.Statut("En cours", "attention");
            case TERMINEE -> new BouclesVue.Statut("Terminée", "succes");
        };
    }

    /** Ville d'un atelier, tirée de son adresse « 3 rue des Artisans, 12000 Rodez » → « Rodez ». */
    static String ville(Atelier atelier) {
        String adresse = atelier.getAdresse();
        String fin = adresse.substring(adresse.lastIndexOf(',') + 1).trim();
        return fin.replaceFirst("^\\d{5}\\s+", "");
    }

    private static Map<Integer, Long> parIdentifiant(List<NombreParIdentifiant> nombres) {
        return nombres.stream().collect(Collectors.toMap(NombreParIdentifiant::id, NombreParIdentifiant::nombre));
    }

    private static Double decimal(BigDecimal valeur) {
        return valeur == null ? null : valeur.doubleValue();
    }

    /** « 72,1 km », ou « — » si la distance n'est pas connue. */
    private static String km(BigDecimal distance) {
        return distance == null ? INCONNU : km(distance.doubleValue());
    }

    private static String km(double distance) {
        return new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(FR)).format(distance) + " km";
    }

    /** « 2 053 kg » (espace insécable) ; « 0 kg » sans pièce emballée. */
    private static String kg(BigDecimal poids) {
        if (poids == null) {
            return "0\u00A0kg";
        }
        return NumberFormat.getIntegerInstance(FR).format(poids).replace(' ', ' ') + " kg";
    }

    private static String majuscule(String texte) {
        return texte.substring(0, 1).toUpperCase(FR) + texte.substring(1);
    }
}
