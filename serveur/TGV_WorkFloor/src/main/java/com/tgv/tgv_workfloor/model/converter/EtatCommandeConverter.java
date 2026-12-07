package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.EtatCommande;

import jakarta.persistence.Converter;

/** {@link EtatCommande} &lt;-&gt; identifiant de la table de référence ETAT_COMMANDE. */
@Converter
public class EtatCommandeConverter extends IdentifiantEnumConverter<EtatCommande> {

    public EtatCommandeConverter() {
        super(EtatCommande.class);
    }
}
