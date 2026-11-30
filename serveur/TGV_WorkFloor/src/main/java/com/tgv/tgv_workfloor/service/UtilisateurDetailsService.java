package com.tgv.tgv_workfloor.service;

import com.tgv.tgv_workfloor.model.Utilisateur;
import com.tgv.tgv_workfloor.repository.UtilisateurRepository;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/** Charge un utilisateur depuis la base pour Spring Security, à partir de son login. */
@Service
public class UtilisateurDetailsService implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    public UtilisateurDetailsService(UtilisateurRepository utilisateurRepository) {
        this.utilisateurRepository = utilisateurRepository;
    }

    /**
     * Renvoie l'utilisateur correspondant au login, avec son hash, son rôle et son état actif.
     * Un utilisateur inactif est chargé mais désactivé : Spring Security refuse alors sa connexion.
     *
     * @throws UsernameNotFoundException si aucun utilisateur n'a ce login
     */
    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        Utilisateur utilisateur = utilisateurRepository.findByLogin(login)
                .orElseThrow(() -> new UsernameNotFoundException("Aucun utilisateur avec le login " + login));

        return User.withUsername(utilisateur.getLogin())
                .password(utilisateur.getMotDePasse())
                .roles(utilisateur.getRole().name())
                .disabled(!utilisateur.isActif())
                .build();
    }
}
