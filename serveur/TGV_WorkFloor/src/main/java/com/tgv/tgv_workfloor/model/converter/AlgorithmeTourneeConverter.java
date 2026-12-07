package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.AlgorithmeTournee;

import jakarta.persistence.Converter;

/** {@link AlgorithmeTournee} &lt;-&gt; identifiant de la table de référence ALGORITHME. */
@Converter
public class AlgorithmeTourneeConverter extends IdentifiantEnumConverter<AlgorithmeTournee> {

    public AlgorithmeTourneeConverter() {
        super(AlgorithmeTournee.class);
    }
}
