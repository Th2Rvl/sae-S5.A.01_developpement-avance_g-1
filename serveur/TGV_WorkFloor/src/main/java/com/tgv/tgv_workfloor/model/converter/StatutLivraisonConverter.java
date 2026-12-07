package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.StatutLivraison;

import jakarta.persistence.Converter;

/** {@link StatutLivraison} &lt;-&gt; identifiant de la table de référence STATUT_LIVRAISON. */
@Converter
public class StatutLivraisonConverter extends IdentifiantEnumConverter<StatutLivraison> {

    public StatutLivraisonConverter() {
        super(StatutLivraison.class);
    }
}
