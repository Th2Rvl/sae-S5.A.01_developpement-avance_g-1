package com.tgv.tgv_workfloor.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tgv.tgv_workfloor.model.PieceCatalogue;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;

/** Accès aux pièces du catalogue. */
public interface PieceCatalogueRepository extends JpaRepository<PieceCatalogue, Integer> {

    /** Pièces encore proposées dans la saisie des commandes, triées par référence. */
    List<PieceCatalogue> findByActifTrueOrderByReferenceAsc();

    /** Vrai si une pièce, active ou retirée, porte déjà cette référence (insensible à la casse). */
    boolean existsByReferenceIgnoreCase(String reference);

    /** Vrai si une autre pièce que celle-ci porte déjà cette référence (insensible à la casse). */
    boolean existsByReferenceIgnoreCaseAndIdNot(String reference, Integer id);

    /**
     * Commandes non livrées contenant l'une des pièces données, triées par identifiant de commande.
     * Une commande partiellement livrée est encore en cours : seule « LIVREE » est exclue.
     */
    @Query("""
            select new com.tgv.tgv_workfloor.repository.PieceEnCommande(e.piece.id, e.commande.id)
            from Exemplaire e
            where e.piece.id in :idsPieces
              and e.commande.etat <> :etatLivree
            order by e.commande.id""")
    List<PieceEnCommande> trouverCommandesNonLivrees(@Param("idsPieces") Collection<Integer> idsPieces,
                                                     @Param("etatLivree") EtatCommande etatLivree);
}
