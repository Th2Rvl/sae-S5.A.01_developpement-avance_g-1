package com.tgv.tgv_workfloor.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;

/** Découpage commun des listes en pages (clients, catalogue, commandes, suivi des pièces). */
class PageDeListeTest {

    private static final List<Integer> VINGT = IntStream.rangeClosed(1, 20).boxed().toList();

    @Test
    void decouper_premierePage() {
        PageDeListe<Integer> page = PageDeListe.decouper(VINGT, 1, 9);

        assertThat(page.elements()).containsExactly(1, 2, 3, 4, 5, 6, 7, 8, 9);
        assertThat(page.page()).isEqualTo(1);
        assertThat(page.pages()).isEqualTo(3);
        assertThat(page.total()).isEqualTo(20);
        assertThat(page.aUnePagePrecedente()).isFalse();
        assertThat(page.aUnePageSuivante()).isTrue();
    }

    @Test
    void decouper_dernierePageIncomplete() {
        PageDeListe<Integer> page = PageDeListe.decouper(VINGT, 3, 9);

        assertThat(page.elements()).containsExactly(19, 20);
        assertThat(page.aUnePagePrecedente()).isTrue();
        assertThat(page.aUnePageSuivante()).isFalse();
    }

    @Test
    void decouper_pageHorsBornes_estRamenee() {
        assertThat(PageDeListe.decouper(VINGT, 99, 9).page()).isEqualTo(3);
        assertThat(PageDeListe.decouper(VINGT, 0, 9).page()).isEqualTo(1);
    }

    @Test
    void decouper_listeVide_aUnePage() {
        PageDeListe<Integer> page = PageDeListe.decouper(List.of(), 1, 9);

        assertThat(page.elements()).isEmpty();
        assertThat(page.pages()).isEqualTo(1);
        assertThat(page.total()).isZero();
    }
}
