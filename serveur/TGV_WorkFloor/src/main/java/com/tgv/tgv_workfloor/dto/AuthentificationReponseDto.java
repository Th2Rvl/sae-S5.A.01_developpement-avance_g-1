package com.tgv.tgv_workfloor.dto;

import java.time.Instant;

public record AuthentificationReponseDto(
    String jeton,
    Instant expireLe,
    String role
) {}
