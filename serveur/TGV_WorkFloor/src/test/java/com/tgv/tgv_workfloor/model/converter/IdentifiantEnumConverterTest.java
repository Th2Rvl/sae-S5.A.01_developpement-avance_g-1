package com.tgv.tgv_workfloor.model.converter;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

import com.tgv.tgv_workfloor.model.enums.EtatCommande;
import com.tgv.tgv_workfloor.model.enums.Role;

/** Identifiants des tables de référence de la migration V5 : position de la constante + 1. */
class IdentifiantEnumConverterTest {

    private final RoleConverter roles = new RoleConverter();
    private final EtatCommandeConverter etatsCommande = new EtatCommandeConverter();

    @Test
    void enumVersIdentifiant_suitLOrdreDesLignesDeV5() {
        assertThat(roles.convertToDatabaseColumn(Role.OPERATEUR)).isEqualTo(1);
        assertThat(roles.convertToDatabaseColumn(Role.LIVREUR)).isEqualTo(2);
        assertThat(etatsCommande.convertToDatabaseColumn(EtatCommande.PARTIELLEMENT_LIVREE)).isEqualTo(5);
    }

    @Test
    void identifiantVersEnum_retrouveLaConstante() {
        for (EtatCommande etat : EtatCommande.values()) {
            assertThat(etatsCommande.convertToEntityAttribute(etatsCommande.convertToDatabaseColumn(etat)))
                    .isEqualTo(etat);
        }
    }

    @Test
    void valeurNulle_resteNulle() {
        assertThat(roles.convertToDatabaseColumn(null)).isNull();
        assertThat(roles.convertToEntityAttribute(null)).isNull();
    }

    @Test
    void identifiantInconnu_estRefuse() {
        assertThatThrownBy(() -> roles.convertToEntityAttribute(3))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Role");
        assertThatThrownBy(() -> roles.convertToEntityAttribute(0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
