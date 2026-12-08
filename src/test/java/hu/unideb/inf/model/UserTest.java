package hu.unideb.inf.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UserTest {

    private static final LocalDate HARMINC_EVES = LocalDate.now().minusYears(30).minusDays(1);

    private static User ferfi(Goal goal) {
        return new User("Peti", 180, HARMINC_EVES, Sex.FERFI, ActivityLevel.MERSEKELT, goal);
    }

    private static User no(Goal goal) {
        return new User("Anna", 165, LocalDate.now().minusYears(25).minusDays(1),
                Sex.NO, ActivityLevel.KONNYU, goal);
    }

    @Test
    void ferfiNapiKcalTartas() {
        assertEquals(2759, ferfi(Goal.TARTAS).getDailyKcal(80));
    }

    @Test
    void noNapiKcalFogyas() {
        assertEquals(1350, no(Goal.FOGYAS).getDailyKcal(60));
    }

    @Test
    void celModositjaAKcalt() {
        double tartas = no(Goal.TARTAS).getDailyKcal(60);
        assertEquals(tartas - 500, no(Goal.FOGYAS).getDailyKcal(60));
        assertEquals(tartas + 300, no(Goal.HIZAS).getDailyKcal(60));
    }

    @Test
    void nagyobbSulyTobbKcal() {
        assertTrue(ferfi(Goal.TARTAS).getDailyKcal(90) > ferfi(Goal.TARTAS).getDailyKcal(80));
    }

    @Test
    void azAktivitasSzorzoNoveliAKcalt() {
        User ulo = new User("a", 180, HARMINC_EVES, Sex.FERFI, ActivityLevel.ULO, Goal.TARTAS);
        User aktiv = new User("b", 180, HARMINC_EVES, Sex.FERFI, ActivityLevel.AKTIV, Goal.TARTAS);
        assertTrue(aktiv.getDailyKcal(80) > ulo.getDailyKcal(80));
    }

    @Test
    void makroCelokANapiKcalbol() {
        assertEquals(100, User.proteinTarget(2000));
        assertEquals(67, User.fatTarget(2000));
        assertEquals(250, User.carbsTarget(2000));
    }

    @Test
    void korMegvaltozikASzuletesnapon() {
        User mar = new User("a", 180, LocalDate.now().minusYears(30), Sex.FERFI, ActivityLevel.ULO, Goal.TARTAS);
        User meg = new User("b", 180, LocalDate.now().minusYears(30).plusDays(1), Sex.FERFI, ActivityLevel.ULO, Goal.TARTAS);
        assertEquals(30, mar.getAge());
        assertEquals(29, meg.getAge());
    }
}
