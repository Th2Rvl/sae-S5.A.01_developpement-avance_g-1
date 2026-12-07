package com.tgv.tgv_workfloor.controller.api;

import com.tgv.tgv_workfloor.dto.AuthentificationReponseDto;
import com.tgv.tgv_workfloor.dto.AuthentificationRequeteDto;
import com.tgv.tgv_workfloor.service.AuthService;
import com.tgv.tgv_workfloor.service.JetonService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController()
@RequestMapping("/api")
public class AuthApiController {

    private final AuthService authService;

    public AuthApiController(AuthService service) {
        this.authService = service;
    }

    @PostMapping("/connexion")
    public ResponseEntity<AuthentificationReponseDto> authentification(
            @Valid @RequestBody AuthentificationRequeteDto requete) {
        AuthentificationReponseDto reponse = authService.connecter(requete);
        return ResponseEntity.ok(reponse);
    }
}
