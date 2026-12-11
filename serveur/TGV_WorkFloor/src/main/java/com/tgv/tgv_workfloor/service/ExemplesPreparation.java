package com.tgv.tgv_workfloor.service;

import java.util.List;
import java.util.Optional;

/**
 * Commandes prêtes à livrer et leurs pièces, en attendant la lecture en base (maquette A11).
 * À remplacer par les repositories COMMANDE et EXEMPLAIRE lors du branchement de l'API.
 */
final class ExemplesPreparation {

    private ExemplesPreparation() {
    }

    /**
     * Pièce fabriquée.
     * @param joursAvantJeudi la pièce a été fabriquée ce nombre de jours avant le jeudi de livraison
     */
    record PieceExemple(int id, String designation, int kg, int joursAvantJeudi) {

        String reference() {
            return "P-" + id;
        }
    }

    record CommandeExemple(int id, String client, List<PieceExemple> pieces) {

        String reference() {
            return String.format("CMD-%04d", id);
        }

        int poids() {
            return pieces.stream().mapToInt(PieceExemple::kg).sum();
        }

        /** Nombre de jours avant le jeudi depuis lequel attend la pièce la plus ancienne. */
        int joursEnStock() {
            return pieces.stream().mapToInt(PieceExemple::joursAvantJeudi).max().orElse(0);
        }
    }

    static final List<CommandeExemple> COMMANDES = List.of(
            new CommandeExemple(181, "Scierie Marty", List.of(
                    new PieceExemple(2031, "Platine acier 600 × 400", 28, 29),
                    new PieceExemple(2032, "Lot de visserie M16", 6, 25),
                    new PieceExemple(2033, "Timon de remorque", 48, 20))),
            new CommandeExemple(186, "Garage Fabre PL", List.of(
                    new PieceExemple(2044, "Support de palier", 22, 22),
                    new PieceExemple(2045, "Support de palier", 22, 22))),
            new CommandeExemple(189, "Hydro Aveyron", List.of(
                    new PieceExemple(2056, "Garde-corps 2,5 m", 42, 15),
                    new PieceExemple(2057, "Garde-corps 2,5 m", 42, 13),
                    new PieceExemple(2058, "Grille de protection 1 × 2 m", 31, 10),
                    new PieceExemple(2059, "Platine de fixation", 18, 9))),
            new CommandeExemple(192, "Métallerie Causse", List.of(
                    new PieceExemple(2061, "Couvercle de cuve Ø 800", 35, 9),
                    new PieceExemple(2062, "Grille de protection 1 × 2 m", 31, 8))),
            new CommandeExemple(193, "SARL Vabre Agri", List.of(
                    new PieceExemple(2071, "Timon de remorque", 48, 8),
                    new PieceExemple(2072, "Platine acier 600 × 400", 28, 8))),
            new CommandeExemple(194, "Ateliers du Lévézou", List.of(
                    new PieceExemple(2081, "Support de palier renforcé", 38, 8))));

    static Optional<CommandeExemple> commande(int id) {
        return COMMANDES.stream().filter(c -> c.id() == id).findFirst();
    }

    static Optional<CommandeExemple> commandeDeLaPiece(int pieceId) {
        return COMMANDES.stream().filter(c -> c.pieces().stream().anyMatch(p -> p.id() == pieceId)).findFirst();
    }

    static Optional<PieceExemple> piece(int pieceId) {
        return COMMANDES.stream().flatMap(c -> c.pieces().stream()).filter(p -> p.id() == pieceId).findFirst();
    }
}
