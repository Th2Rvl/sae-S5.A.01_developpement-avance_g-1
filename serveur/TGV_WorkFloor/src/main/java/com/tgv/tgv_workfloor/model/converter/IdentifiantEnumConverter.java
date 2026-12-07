package com.tgv.tgv_workfloor.model.converter;

import jakarta.persistence.AttributeConverter;

/**
 * Convertit un enum en identifiant de sa table de référence (migration V5) et inversement.
 * <p>
 * Les tables de référence sont remplies dans l'ordre des constantes : identifiant = position + 1.
 * Ne jamais réordonner les constantes d'un enum ; une nouvelle valeur s'ajoute à la fin, dans l'enum
 * et dans sa table de référence (nouvelle migration).
 *
 * @param <E> enum aligné sur une table de référence
 */
public abstract class IdentifiantEnumConverter<E extends Enum<E>> implements AttributeConverter<E, Integer> {

    private final E[] valeurs;

    protected IdentifiantEnumConverter(Class<E> type) {
        this.valeurs = type.getEnumConstants();
    }

    @Override
    public Integer convertToDatabaseColumn(E valeur) {
        return valeur == null ? null : valeur.ordinal() + 1;
    }

    @Override
    public E convertToEntityAttribute(Integer identifiant) {
        if (identifiant == null) {
            return null;
        }
        if (identifiant < 1 || identifiant > valeurs.length) {
            throw new IllegalArgumentException("Identifiant " + identifiant + " inconnu pour "
                    + valeurs[0].getDeclaringClass().getSimpleName());
        }
        return valeurs[identifiant - 1];
    }
}
