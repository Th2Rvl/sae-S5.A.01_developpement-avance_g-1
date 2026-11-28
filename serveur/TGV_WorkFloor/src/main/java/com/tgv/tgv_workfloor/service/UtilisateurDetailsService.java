package com.tgv.tgv_workfloor.service;

import com.tgv.tgv_workfloor.repository.UtilisateurRepository;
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
     *
     * @throws UsernameNotFoundException si aucun utilisateur n'a ce login
     */
    @Override
    public UserDetails loadUserByUsername(String login) throws UsernameNotFoundException {
        throw new UnsupportedOperationException("À implémenter");
    }
}
