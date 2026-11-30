package com.tgv.tgv_workfloor.controller;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

/**
 * Données communes au header de toutes les pages de l'atelier.
 */
@ControllerAdvice
class EnTeteControllerAdvice {

    private static final ZoneId FUSEAU = ZoneId.of("Europe/Paris");
    private static final DateTimeFormatter FORMAT_DATE =
            DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.FRENCH);

    /** Date du jour affichée dans le header, ex. « Jeudi 1 octobre 2026 ». */
    @ModelAttribute("dateDuJour")
    String dateDuJour() {
        String date = LocalDate.now(FUSEAU).format(FORMAT_DATE);
        return Character.toUpperCase(date.charAt(0)) + date.substring(1);
    }
}
