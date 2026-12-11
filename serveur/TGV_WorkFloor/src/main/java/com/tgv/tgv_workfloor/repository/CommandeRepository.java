package com.tgv.tgv_workfloor.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.tgv.tgv_workfloor.model.Commande;
import com.tgv.tgv_workfloor.model.enums.EtatCommande;

/** Accès aux commandes. */
public interface CommandeRepository extends JpaRepository<Commande, Integer> {

    /** Commandes à livrer à une date (ex. le prochain jeudi), avec leur client, dans l'ordre de saisie. */
    @Query("select c from Commande c join fetch c.client where c.datePrevue = :datePrevue order by c.id")
    List<Commande> findAvecClientByDatePrevue(@Param("datePrevue") LocalDate datePrevue);

    /**
     * Commandes correspondant aux filtres de la liste (A5), avec leur client, de la livraison la plus lointaine
     * à la plus proche. Chaque critère est facultatif : null = pas de filtre.
     */
    @Query("""
            select c from Commande c join fetch c.client
            where (:idClient is null or c.client.id = :idClient)
              and (:etat is null or c.etat = :etat)
              and (:dateDebut is null or c.datePrevue >= :dateDebut)
            order by c.datePrevue desc, c.id desc""")
    List<Commande> rechercher(@Param("idClient") Integer idClient,
                              @Param("etat") EtatCommande etat,
                              @Param("dateDebut") LocalDate dateDebut);

    /** Une commande avec son client (détail A6). */
    @Query("select c from Commande c join fetch c.client where c.id = :id")
    Optional<Commande> findAvecClientById(@Param("id") Integer id);

    /** Nombre de commandes de chacun des clients ; un client sans commande n'apparaît pas dans le résultat. */
    @Query("""
            select new com.tgv.tgv_workfloor.repository.NombreDeCommandes(c.client.id, count(c))
            from Commande c
            where c.client.id in :idsClients
            group by c.client.id""")
    List<NombreDeCommandes> compterParClient(@Param("idsClients") Collection<Integer> idsClients);

    /** Nombre de commandes d'un client (une commande empêche sa suppression : clé étrangère RESTRICT). */
    long countByClientId(Integer idClient);
}
