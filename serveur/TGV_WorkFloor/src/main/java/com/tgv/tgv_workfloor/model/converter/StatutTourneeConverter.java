package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.StatutTournee;

import jakarta.persistence.Converter;

/** {@link StatutTournee} &lt;-&gt; identifiant de la table de référence STATUT_TOURNEE. */
@Converter
public class StatutTourneeConverter extends IdentifiantEnumConverter<StatutTournee> {

    public StatutTourneeConverter() {
        super(StatutTournee.class);
    }
}
