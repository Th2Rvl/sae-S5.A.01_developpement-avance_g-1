package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.EtatExemplaire;

import jakarta.persistence.Converter;

/** {@link EtatExemplaire} &lt;-&gt; identifiant de la table de référence ETAT_EXEMPLAIRE. */
@Converter
public class EtatExemplaireConverter extends IdentifiantEnumConverter<EtatExemplaire> {

    public EtatExemplaireConverter() {
        super(EtatExemplaire.class);
    }
}
