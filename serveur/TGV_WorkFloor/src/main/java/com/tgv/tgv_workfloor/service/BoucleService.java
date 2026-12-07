package com.tgv.tgv_workfloor.service;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.tgv.tgv_workfloor.dto.BouclesVue;
import com.tgv.tgv_workfloor.exception.BoucleIntrouvableException;

/**
 * Données de la page Boucles de livraison (maquette A9).
 * TODO : remplacer ces données par l'API des boucles (calcul de l'ordre des arrêts et des distances).
 */
@Service
public class BoucleService {

    private static final Locale FR = Locale.FRENCH;
    private static final DateTimeFormatter FORMAT_DATE = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FR);

    private static final BouclesVue.Statut EN_COURS = new BouclesVue.Statut("En cours", "attention");
    private static final BouclesVue.Statut TERMINEE = new BouclesVue.Statut("Terminée", "succes");

    /** L'atelier T.G.V, départ et arrivée de chaque boucle. */
    private static final BouclesVue.Point ATELIER = new BouclesVue.Point("Atelier T.G.V, Rodez", 44.3422, 2.5537);

    /** Clients livrés (nom, ville, position approchée). */
    private static final Lieu FABRE = new Lieu("Garage Fabre PL", "Sébazac-Concourès", 44.4053, 2.6030);
    private static final Lieu CAUSSE = new Lieu("Métallerie Causse", "Onet-le-Château", 44.3660, 2.5938);
    private static final Lieu HYDRO = new Lieu("Hydro Aveyron", "Rodez", 44.3510, 2.5745);
    private static final Lieu BATI = new Lieu("Bâti-Rouergue", "Olemps", 44.3440, 2.5310);
    private static final Lieu MARTY = new Lieu("Scierie Marty", "Druelle", 44.3640, 2.5010);
    private static final Lieu LEVEZOU = new Lieu("Ateliers du Lévézou", "Flavin", 44.2880, 2.6040);
    private static final Lieu VABRE = new Lieu("SARL Vabre Agri", "Luc-la-Primaube", 44.3120, 2.5350);
    private static final Lieu PUECH = new Lieu("Chaudronnerie Puech", "Bozouls", 44.4710, 2.7220);
    private static final Lieu ANDRIEU = new Lieu("Menuiserie Andrieu", "Baraqueville", 44.2770, 2.4330);

    /**
     * Boucles de la maquette A9, la plus récente d'abord. Trajets en dixièmes de km (le dernier est le retour
     * à l'atelier) : leur somme donne la distance totale de la maquette.
     */
    private static final List<BoucleExemple> BOUCLES = List.of(
            new BoucleExemple(4, LocalDate.of(2026, 10, 1), EN_COURS, "Approchée", "algorithme maison", 2053,
                    List.of(new Etape(FABRE, 82, 1), new Etape(CAUSSE, 54, 2), new Etape(HYDRO, 41, 3),
                            new Etape(BATI, 63, 1), new Etape(MARTY, 78, 2), new Etape(LEVEZOU, 196, 2),
                            new Etape(VABRE, 112, 1)), 95),
            new BoucleExemple(3, LocalDate.of(2026, 9, 24), TERMINEE, "Exacte", "bibliothèque", 1486,
                    List.of(new Etape(ANDRIEU, 184, 2), new Etape(MARTY, 91, 1), new Etape(BATI, 60, 2),
                            new Etape(HYDRO, 32, 1), new Etape(CAUSSE, 40, 3), new Etape(FABRE, 65, 1)), 176),
            new BoucleExemple(2, LocalDate.of(2026, 9, 17), TERMINEE, "Exacte", "algorithme maison", 2318,
                    List.of(new Etape(PUECH, 231, 3), new Etape(FABRE, 126, 1), new Etape(CAUSSE, 54, 2),
                            new Etape(HYDRO, 41, 1), new Etape(BATI, 63, 2), new Etape(MARTY, 78, 1),
                            new Etape(LEVEZOU, 95, 2), new Etape(VABRE, 68, 1)), 57),
            new BoucleExemple(1, LocalDate.of(2026, 9, 10), TERMINEE, "Manuelle", null, 1124,
                    List.of(new Etape(VABRE, 72, 2), new Etape(LEVEZOU, 69, 1), new Etape(HYDRO, 84, 1),
                            new Etape(PUECH, 213, 3), new Etape(FABRE, 98, 1)), 46));

    /**
     * Page des boucles : liste complète et détail de la boucle choisie.
     * @param id boucle à afficher ; null = la boucle en cours, ou à défaut la plus récente
     */
    public BouclesVue page(Integer id) {
        BoucleExemple choisie = id == null ? parDefaut() : exemple(id);
        List<BouclesVue.Resume> resumes = BOUCLES.stream()
                .map(b -> new BouclesVue.Resume(b.id(), majuscule(b.date().format(FORMAT_DATE)), b.statut(),
                        km(b.distance()), b.etapes().size(), methode(b), b.id().equals(choisie.id())))
                .toList();
        return new BouclesVue(resumes, detail(choisie));
    }

    private static BouclesVue.Detail detail(BoucleExemple b) {
        List<BouclesVue.Arret> arrets = new ArrayList<>();
        int cumul = 0;
        int numero = 0;
        for (Etape e : b.etapes()) {
            cumul += e.trajet();
            numero++;
            arrets.add(new BouclesVue.Arret(numero, e.lieu().nom(), e.lieu().ville(), km(e.trajet()), km(cumul),
                    e.colis(), e.lieu().lat(), e.lieu().lon()));
        }
        cumul += b.retour();
        BouclesVue.Arret retour = new BouclesVue.Arret(0, "Retour atelier", "Rodez", km(b.retour()), km(cumul), 0,
                ATELIER.lat(), ATELIER.lon());
        int colis = b.etapes().stream().mapToInt(Etape::colis).sum();
        return new BouclesVue.Detail(b.id(), "Boucle du " + b.date().format(FORMAT_DATE), b.statut(),
                km(b.distance()), b.etapes().size(), colis, kg(b.poids()), b.precision(),
                b.outil() == null ? "saisie à la main" : b.outil(), ATELIER, arrets, retour);
    }

    /** « Approchée — algorithme maison », ou « Saisie manuelle » pour un ordre saisi à la main. */
    private static String methode(BoucleExemple b) {
        return b.outil() == null ? "Saisie manuelle" : b.precision() + " — " + b.outil();
    }

    private static BoucleExemple parDefaut() {
        return BOUCLES.stream().filter(b -> b.statut() == EN_COURS).findFirst()
                .orElseGet(() -> BOUCLES.stream().max(Comparator.comparing(BoucleExemple::date)).orElseThrow());
    }

    private static BoucleExemple exemple(Integer id) {
        return BOUCLES.stream().filter(b -> b.id().equals(id)).findFirst()
                .orElseThrow(() -> new BoucleIntrouvableException(id));
    }

    /** Distance en dixièmes de km → « 72,1 km ». */
    private static String km(int dixiemes) {
        DecimalFormat format = new DecimalFormat("0.0", DecimalFormatSymbols.getInstance(FR));
        return format.format(dixiemes / 10.0) + " km";
    }

    /** Poids en kg → « 2 053 kg » (espace insécable). */
    private static String kg(int poids) {
        return NumberFormat.getIntegerInstance(FR).format(poids).replace(' ', ' ') + " kg";
    }

    private static String majuscule(String texte) {
        return texte.substring(0, 1).toUpperCase(FR) + texte.substring(1);
    }

    /** Boucle de démonstration ; outil null = ordre saisi à la main ; retour en dixièmes de km. */
    private record BoucleExemple(Integer id, LocalDate date, BouclesVue.Statut statut, String precision,
                                 String outil, int poids, List<Etape> etapes, int retour) {

        int distance() {
            return etapes.stream().mapToInt(Etape::trajet).sum() + retour;
        }
    }

    /** Arrêt de démonstration : client livré, trajet depuis l'arrêt précédent (dixièmes de km), nombre de colis. */
    private record Etape(Lieu lieu, int trajet, int colis) {
    }

    private record Lieu(String nom, String ville, double lat, double lon) {
    }
}
