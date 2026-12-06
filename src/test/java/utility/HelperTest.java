package utility;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HelperTest {

    @Test
    void tobbszoroSzokozEgyreCsokken() {
        assertEquals("Kiss Anna", Helper.filterString("Kiss    Anna"));
    }

    @Test
    void szeleninSzokozKikerul() {
        assertEquals("Anna", Helper.filterString("   Anna  "));
    }

    @Test
    void specialisKarakterekEsSzamokKikerulnek() {
        assertEquals("Anna", Helper.filterString("An1na@!"));
    }

    @Test
    void ekezetKotojelEsAposztrofMarad() {
        assertEquals("Nagy-Kovács Éva O'Neil", Helper.filterString("Nagy-Kovács Éva O'Neil"));
    }

    @Test
    void kozbeniSpecialisKarakterNemHagyKetSzokozt() {
        assertEquals("Anna Kiss", Helper.filterString("Anna @ Kiss"));
    }
}
