    package com.tgv.tgv_workfloor.dto;

import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Message affiché au-dessus d'une page après une action (composant bandeauInterruption).
 * type : 'succes', 'erreur', 'avertissement' ou 'information'.
 * Seule façon de passer un message flash dans les contrôleurs de l'interface Atelier :
 * {@code MessageFlash.succes("Client enregistré.").ajouterA(redirection);}
 */
public record MessageFlash(String type, String texte) {

    public static MessageFlash succes(String texte) {
        return new MessageFlash("succes", texte);
    }

    public static MessageFlash erreur(String texte) {
        return new MessageFlash("erreur", texte);
    }

    public static MessageFlash information(String texte) {
        return new MessageFlash("information", texte);
    }

    public static MessageFlash avertissement(String texte) {
        return new MessageFlash("avertissement", texte);
    }

    /** Ajoute le message aux attributs flash lus par les pages après la redirection (typeMessage, message). */
    public void ajouterA(RedirectAttributes redirection) {
        redirection.addFlashAttribute("typeMessage", type);
        redirection.addFlashAttribute("message", texte);
    }
}
