package com.tgv.tgv_workfloor.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.tgv.tgv_workfloor.dto.TableauDeBordVue;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.BonRecu;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.CommandeLivraison;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Indicateur;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Livraison;
import com.tgv.tgv_workfloor.dto.TableauDeBordVue.Tournee;

/**
 * Prépare les données de la page Tableau de bord.
 * TODO : remplacer les données de la maquette par des requêtes sur les repositories
 * (commandes, pièces, tournée, bons) quand les entités JPA seront créées.
 */
@Service
public class TableauDeBordService {

    public TableauDeBordVue obtenir() {
        List<Indicateur> indicateurs = List.of(
                new Indicateur("Tournée du jour", "3 / 7", "arrêts livrés · 72,1 km", "/atelier/bons"),
                new Indicateur("Pièces à faire", "6", "dont 4 pour le 08/10", "/atelier/pieces"),
                new Indicateur("En fabrication", "8", "sur 4 commandes", "/atelier/pieces"),
                new Indicateur("Fabriquées, à livrer", "5", "prêtes pour le 08/10", "/atelier/pieces"));

        Livraison livraison = new Livraison("Livraison du jeudi 8 octobre", List.of(
                new CommandeLivraison("CMD-0191", "/atelier/commandes/191", "Bâti-Rouergue", 1, 3, "En préparation", "neutre"),
                new CommandeLivraison("CMD-0192", "/atelier/commandes/192", "Chaudronnerie Puech", 0, 2, "En préparation", "neutre"),
                new CommandeLivraison("CMD-0193", "/atelier/commandes/193", "SARL Vabre Agri", 2, 2, "Prête", "info"),
                new CommandeLivraison("CMD-0194", "/atelier/commandes/194", "Ateliers du Lévézou", 2, 4, "En préparation", "neutre")));

        Tournee tournee = new Tournee("En cours", "attention", "Arrêt 3 sur 7 · Hydro Aveyron, Rodez", 3, 7, List.of(
                new BonRecu("BL-…-03", "/atelier/bons", "Hydro Aveyron", "Conforme", "succes"),
                new BonRecu("BL-…-02", "/atelier/bons", "Métallerie Causse", "Avec réserves", "attention"),
                new BonRecu("BL-…-01", "/atelier/bons", "Garage Fabre PL", "Conforme", "succes")),
                "/atelier/boucles");

        return new TableauDeBordVue(indicateurs, livraison, tournee);
    }
}
