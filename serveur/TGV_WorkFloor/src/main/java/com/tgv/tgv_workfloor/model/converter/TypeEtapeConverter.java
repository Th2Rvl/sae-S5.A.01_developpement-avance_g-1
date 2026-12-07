package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.TypeEtape;

import jakarta.persistence.Converter;

/** {@link TypeEtape} &lt;-&gt; identifiant de la table de référence TYPE_ETAPE. */
@Converter
public class TypeEtapeConverter extends IdentifiantEnumConverter<TypeEtape> {

    public TypeEtapeConverter() {
        super(TypeEtape.class);
    }
}
