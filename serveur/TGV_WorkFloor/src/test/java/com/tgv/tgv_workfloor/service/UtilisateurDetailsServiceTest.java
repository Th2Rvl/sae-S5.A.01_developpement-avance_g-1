package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.tgv.tgv_workfloor.model.Utilisateur;
import com.tgv.tgv_workfloor.model.enums.Role;
import com.tgv.tgv_workfloor.repository.UtilisateurRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class UtilisateurDetailsServiceTest {

    private UtilisateurRepository utilisateurRepository;
    private UtilisateurDetailsService service;

    @BeforeEach
    void preparer() {
        utilisateurRepository = mock(UtilisateurRepository.class);
        service = new UtilisateurDetailsService(utilisateurRepository);
    }

    private Utilisateur utilisateur(boolean actif) {
        Utilisateur utilisateur = mock(Utilisateur.class);
        when(utilisateur.getLogin()).thenReturn("jfabre");
        when(utilisateur.getMotDePasse()).thenReturn("$2a$10$hashFictifPourLeTest");
        when(utilisateur.getRole()).thenReturn(Role.OPERATEUR);
        when(utilisateur.isActif()).thenReturn(actif);
        return utilisateur;
    }

    @Test
    void loadUserByUsername_loginExistant_renvoieLUtilisateurAvecSonRole() {
        Utilisateur utilisateur = utilisateur(true);
        when(utilisateurRepository.findByLogin("jfabre")).thenReturn(Optional.of(utilisateur));

        UserDetails details = service.loadUserByUsername("jfabre");

        assertThat(details.getUsername()).isEqualTo("jfabre");
        assertThat(details.getPassword()).isEqualTo("$2a$10$hashFictifPourLeTest");
        assertThat(details.getAuthorities()).extracting("authority").containsExactly("ROLE_OPERATEUR");
        assertThat(details.isEnabled()).isTrue();
    }

    @Test
    void loadUserByUsername_loginInconnu_leveUsernameNotFoundException() {
        when(utilisateurRepository.findByLogin("inconnu")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.loadUserByUsername("inconnu"))
                .isInstanceOf(UsernameNotFoundException.class);
    }

    @Test
    void loadUserByUsername_utilisateurInactif_estDesactive() {
        Utilisateur utilisateur = utilisateur(false);
        when(utilisateurRepository.findByLogin("jfabre")).thenReturn(Optional.of(utilisateur));

        assertThat(service.loadUserByUsername("jfabre").isEnabled()).isFalse();
    }
}
