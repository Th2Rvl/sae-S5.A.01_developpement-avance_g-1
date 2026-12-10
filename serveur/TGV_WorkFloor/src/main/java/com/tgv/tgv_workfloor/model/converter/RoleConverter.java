package com.tgv.tgv_workfloor.model.converter;

import com.tgv.tgv_workfloor.model.enums.Role;

import jakarta.persistence.Converter;

/** {@link Role} &lt;-&gt; identifiant de la table de référence ROLE. */
@Converter
public class RoleConverter extends IdentifiantEnumConverter<Role> {

    public RoleConverter() {
        super(Role.class);
    }
}
