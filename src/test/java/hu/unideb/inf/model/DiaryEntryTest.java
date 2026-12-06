package hu.unideb.inf.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiaryEntryTest {

    @Test
    void ertekekAMennyisegreSzamolodnak() {
        Food food = new Food("Teszt", 270, 9, 3, 49);
        DiaryEntry entry = new DiaryEntry(null, LocalDate.now(), null, food, 150);

        assertEquals(405, entry.getKcal(), 1e-9);
        assertEquals(13.5, entry.getProtein(), 1e-9);
        assertEquals(4.5, entry.getFat(), 1e-9);
        assertEquals(73.5, entry.getCarbs(), 1e-9);
    }

    @Test
    void szazGrammEgyenloAzEtelErtekevel() {
        Food food = new Food("Teszt", 52, 0.3, 0.2, 14);
        DiaryEntry entry = new DiaryEntry(null, LocalDate.now(), null, food, 100);

        assertEquals(52, entry.getKcal(), 1e-9);
    }

    @Test
    void datumVisszaolvashato() {
        LocalDate date = LocalDate.of(2026, 11, 28);
        DiaryEntry entry = new DiaryEntry(null, date, null, new Food("Teszt", 1, 1, 1, 1), 10);

        assertEquals(date, entry.getDate());
    }
}
