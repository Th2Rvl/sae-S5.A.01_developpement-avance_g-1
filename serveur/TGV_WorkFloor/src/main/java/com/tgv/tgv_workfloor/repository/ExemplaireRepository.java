package com.tgv.tgv_workfloor.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tgv.tgv_workfloor.model.Exemplaire;
import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;

/** Accès aux exemplaires (pièces fabriquées pour une commande). */
public interface ExemplaireRepository extends JpaRepository<Exemplaire, Integer> {

    /** Nombre d'exemplaires dans un état, ex. A_FAIRE (« Pièces à faire »). */
    long countByEtat(EtatExemplaire etat);

    /** Nombre d'exemplaires dans un état pour les commandes à livrer à une date. */
    long countByEtatAndCommandeDatePrevue(EtatExemplaire etat, LocalDate datePrevue);

    /** Nombre de commandes ayant au moins un exemplaire dans cet état. */
    @Query("select count(distinct e.commande.id) from Exemplaire e where e.etat = :etat")
    long compterCommandesAvecEtat(@Param("etat") EtatExemplaire etat);

    /**
     * Avancement de chaque commande : exemplaires commandés et exemplaires dans un des états « faits ».
     * Une commande sans exemplaire n'apparaît pas dans le résultat.
     */
    @Query("""
            select new com.tgv.tgv_workfloor.repository.AvancementCommande(
                       e.commande.id,
                       count(e),
                       sum(case when e.etat in :etatsFaits then 1 else 0 end))
            from Exemplaire e
            where e.commande.id in :idsCommandes
            group by e.commande.id""")
    List<AvancementCommande> avancementDesCommandes(@Param("idsCommandes") Collection<Integer> idsCommandes,
                                                    @Param("etatsFaits") Collection<EtatExemplaire> etatsFaits);

    /** Exemplaires des commandes, avec leur pièce du catalogue et leur colis éventuel, dans l'ordre de saisie. */
    @Query("""
            select e from Exemplaire e join fetch e.piece left join fetch e.colis
            where e.commande.id in :idsCommandes
            order by e.id""")
    List<Exemplaire> findAvecPieceByCommandeIdIn(@Param("idsCommandes") Collection<Integer> idsCommandes);

    /** Supprime les exemplaires d'une commande (suppression d'une commande, US04). */
    @Modifying(flushAutomatically = true, clearAutomatically = true)   // les entités déjà chargées sont oubliées
    @Query("delete from Exemplaire x where x.commande.id = :idCommande")
    int supprimerDeLaCommande(@Param("idCommande") Integer idCommande);

    /** Poids total (kg) des pièces emballées dans les colis d'une tournée ; null si aucune pièce n'est emballée. */
    @Query("select sum(e.piece.poids) from Exemplaire e where e.colis.tournee.id = :idTournee")
    BigDecimal poidsDeLaTournee(@Param("idTournee") Integer idTournee);
}
