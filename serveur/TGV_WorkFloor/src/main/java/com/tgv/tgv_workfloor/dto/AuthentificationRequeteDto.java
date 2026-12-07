package com.tgv.tgv_workfloor.dto;


import jakarta.validation.constraints.NotBlank;

public record AuthentificationRequeteDto (
    @NotBlank
    String identifiant,

    @NotBlank
    String motDePasse
) {}

