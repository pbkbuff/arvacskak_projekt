package hu.unideb.inf.db;

import hu.unideb.inf.model.ActivityLevel;
import hu.unideb.inf.model.DiaryEntry;
import hu.unideb.inf.model.Food;
import hu.unideb.inf.model.Goal;
import hu.unideb.inf.model.MealCategory;
import hu.unideb.inf.model.Sex;
import hu.unideb.inf.model.User;
import hu.unideb.inf.model.WeightEntry;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DatabaseTest {

    @TempDir
    Path tempDir;

    private Database db;

    @BeforeEach
    void setUp() throws SQLException {
        db = new Database(tempDir.resolve("teszt.db").toString());
    }

    @AfterEach
    void tearDown() throws Exception {
        db.close();
    }

    private User ujUser(String name) throws SQLException {
        User user = new User(name, 170, LocalDate.of(1995, 5, 5), Sex.NO, ActivityLevel.ULO, Goal.TARTAS);
        db.getUserDao().create(user);
        return user;
    }

    private MealCategory etkezes(String name) throws SQLException {
        return db.getMealCategoryDao().queryForEq("nev", name).get(0);
    }

    private Food etel(String name) throws SQLException {
        return db.getFoodDao().queryForEq("nev", name).get(0);
    }

    @Test
    void alapEtkezesekEsEtelekLetrejonnek() throws SQLException {
        assertEquals(4, db.getMealCategoryDao().countOf());
        assertEquals(10, db.getFoodDao().countOf());
    }

    @Test
    void azEtkezesiAranyokOsszegeEgy() throws SQLException {
        double sum = 0;
        for (MealCategory meal : db.getMealCategoryDao().queryForAll()) {
            sum += meal.getKcal_arany();
        }
        assertEquals(1.0, sum, 1e-6);
    }

    @Test
    void ujraMegnyitasNemSzaporitjaAzAlapadatokat() throws Exception {
        db.close();
        db = new Database(tempDir.resolve("teszt.db").toString());

        assertEquals(4, db.getMealCategoryDao().countOf());
        assertEquals(10, db.getFoodDao().countOf());
    }

    @Test
    void etelekMagyarAbeceSzerintVannak() throws SQLException {
        db.addFood(new Food("Árpa", 350, 10, 2, 70));

        List<String> names = db.getFoodsByName().stream().map(Food::getName).toList();

        assertTrue(names.indexOf("Alma") < names.indexOf("Árpa"));
        assertTrue(names.indexOf("Árpa") < names.indexOf("Banán"));
    }

    @Test
    void ujEtelFelvehetoEsAzIdKiosztodik() throws SQLException {
        Food food = new Food("Körte", 57, 0.4, 0.1, 15);

        assertTrue(db.addFood(food));

        assertEquals(11, db.getFoodDao().countOf());
        assertTrue(food.getId() > 0);
    }

    @Test
    void azonosNevuEtelNemVehetoFel() throws SQLException {
        assertFalse(db.addFood(new Food("Alma", 60, 0, 0, 0)));
        assertEquals(10, db.getFoodDao().countOf());
    }

    @Test
    void nagyKisbetuNemSzamitANevnel() throws SQLException {
        assertFalse(db.addFood(new Food("alma", 60, 0, 0, 0)));
        assertFalse(db.addFood(new Food("ALMA", 60, 0, 0, 0)));
        assertEquals(10, db.getFoodDao().countOf());
    }

    @Test
    void szerkesztesnelANevMaradhat() throws SQLException {
        Food edited = new Food("Alma", 60, 0.3, 0.2, 14);
        edited.setId(etel("Alma").getId());

        assertTrue(db.addFood(edited));

        assertEquals(10, db.getFoodDao().countOf());
        assertEquals(60, etel("Alma").getKcal());
    }

    @Test
    void atnevezesMasikEtelNevereNemMegy() throws SQLException {
        Food edited = new Food("ALMA", 89, 1.1, 0.3, 23);
        edited.setId(etel("Banán").getId());

        assertFalse(db.addFood(edited));

        assertEquals("Banán", db.getFoodDao().queryForId(edited.getId()).getName());
    }

    @Test
    void nullaKaloriasEtelFelveheto() throws SQLException {
        assertTrue(db.addFood(new Food("Víz", 0, 0, 0, 0)));
    }

    @Test
    void naploBanNemSzereploEtelTorolheto() throws SQLException {
        Food alma = etel("Alma");

        assertFalse(db.isFoodUsed(alma));
        assertTrue(db.deleteFood(alma));
        assertEquals(9, db.getFoodDao().countOf());
    }

    @Test
    void naploBanSzereploEtelHasznaltnakLatszik() throws SQLException {
        User user = ujUser("Anna");
        db.getDiaryDao().create(new DiaryEntry(user, LocalDate.now(), etkezes("Reggeli"), etel("Alma"), 100));

        assertTrue(db.isFoodUsed(etel("Alma")));
        assertFalse(db.isFoodUsed(etel("Banán")));
    }

    @Test
    void felhasznaloTorleseViszANaplotEsASulytIs() throws SQLException {
        User anna = ujUser("Anna");
        User bela = ujUser("Béla");
        db.addTodayWeight(anna, 60);
        db.addTodayWeight(bela, 80);
        db.getDiaryDao().create(new DiaryEntry(anna, LocalDate.now(), etkezes("Reggeli"), etel("Alma"), 100));
        db.getDiaryDao().create(new DiaryEntry(bela, LocalDate.now(), etkezes("Reggeli"), etel("Alma"), 100));

        db.deleteUser(anna);

        assertEquals(1, db.getUserDao().countOf());
        assertEquals(1, db.getWeightDao().countOf());
        assertEquals(1, db.getDiaryDao().countOf());
        assertEquals(80, db.getCurrentWeight(bela));
        assertEquals(1, db.countDiaryEntries(bela));
    }

    @Test
    void adatNelkuliFelhasznaloIsTorolheto() throws SQLException {
        db.deleteUser(ujUser("Anna"));

        assertEquals(0, db.getUserDao().countOf());
    }

    @Test
    void sulyNelkulNulla() throws SQLException {
        assertEquals(0, db.getCurrentWeight(ujUser("Anna")));
    }

    @Test
    void naponteEgyMeresFelveheto() throws SQLException {
        User user = ujUser("Anna");

        assertTrue(db.addTodayWeight(user, 60));
        assertFalse(db.addTodayWeight(user, 61));

        assertEquals(60, db.getCurrentWeight(user));
    }

    @Test
    void aLegutolsoMeresADontoNemAHozzaadasSorrend() throws SQLException {
        User user = ujUser("Anna");
        db.getWeightDao().create(new WeightEntry(user, LocalDate.now().minusDays(10), 70));

        assertTrue(db.addTodayWeight(user, 68));
        db.getWeightDao().create(new WeightEntry(user, LocalDate.now().minusDays(20), 75));

        assertEquals(68, db.getCurrentWeight(user));
    }

    @Test
    void aSulyFelhasznalonkentKulon() throws SQLException {
        User anna = ujUser("Anna");
        User bela = ujUser("Béla");

        assertTrue(db.addTodayWeight(anna, 60));
        assertTrue(db.addTodayWeight(bela, 80));

        assertEquals(60, db.getCurrentWeight(anna));
        assertEquals(80, db.getCurrentWeight(bela));
    }

    @Test
    void bejegyzesekEtkezesSorrendbenJonnek() throws SQLException {
        User user = ujUser("Anna");
        LocalDate today = LocalDate.now();
        db.getDiaryDao().create(new DiaryEntry(user, today, etkezes("Vacsora"), etel("Rizs (főtt)"), 200));
        db.getDiaryDao().create(new DiaryEntry(user, today, etkezes("Reggeli"), etel("Tojás"), 100));
        db.getDiaryDao().create(new DiaryEntry(user, today, etkezes("Ebéd"), etel("Alma"), 100));

        List<String> meals = db.getDiaryEntries(user, today).stream()
                .map(e -> e.getMealCategory().getName()).toList();

        assertEquals(List.of("Reggeli", "Ebéd", "Vacsora"), meals);
    }

    @Test
    void csakAzAdottFelhasznaloEsNapBejegyzeseiJonnek() throws SQLException {
        User anna = ujUser("Anna");
        User bela = ujUser("Béla");
        LocalDate today = LocalDate.now();
        db.getDiaryDao().create(new DiaryEntry(anna, today, etkezes("Reggeli"), etel("Alma"), 100));
        db.getDiaryDao().create(new DiaryEntry(anna, today.minusDays(1), etkezes("Reggeli"), etel("Banán"), 100));
        db.getDiaryDao().create(new DiaryEntry(bela, today, etkezes("Reggeli"), etel("Tojás"), 100));

        List<DiaryEntry> entries = db.getDiaryEntries(anna, today);

        assertEquals(1, entries.size());
        assertEquals("Alma", entries.get(0).getFood().getName());
    }

    @Test
    void uresNapnakNincsBejegyzese() throws SQLException {
        assertTrue(db.getDiaryEntries(ujUser("Anna"), LocalDate.now()).isEmpty());
    }

    @Test
    void azEtelNevetEsAKaloriatAzAdatbazisbolOlvassaVissza() throws SQLException {
        User user = ujUser("Anna");
        db.getDiaryDao().create(new DiaryEntry(user, LocalDate.now(), etkezes("Reggeli"), etel("Tojás"), 200));

        DiaryEntry entry = db.getDiaryEntries(user, LocalDate.now()).get(0);

        assertEquals("Tojás", entry.getFood().getName());
        assertEquals(286, entry.getKcal(), 1e-9);
    }
}
