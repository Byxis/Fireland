package fr.byxis.fireland.notebook.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.nest.file.NestInstaller;
import fr.byxis.fireland.notebook.player.Fact;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class NotebookFileTest
{
    @TempDir
    private Path m_folder;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Pages read(String _guide, String _creatures, String _places) throws IOException
    {
        return ShippedFiles.read(m_folder, "notebook.yml",
                "guide: " + _guide + "\ncreatures: " + _creatures + "\nnests: {}\nplaces: " + _places + "\n", NotebookFile::load);
    }

    @Test
    void readsEachKindOfPage() throws IOException
    {
        Pages pages = read("{ thirst: { low: { effects: [unluck], worlds: [bunker] }, empty: { deeds: [parched] } } }",
                "{ infected: { creature: Infecte, thresholds: [1, 25], sketch: infected } }",
                "{ plant: { region: centrale, notes: [plant-1], nest: centrale-nucleaire }, dock: { region: port } }");

        assertEquals(List.of(
                new GuidePage("thirst", List.of(Set.of(new Fact(Fact.Kind.EFFECT, "unluck"), new Fact(Fact.Kind.WORLD, "bunker")),
                        Set.of(Fact.of(Deed.PARCHED)))),
                new CreaturePage("infected", "Infecte", List.of(1, 25), Optional.empty(), Optional.of("infected")),
                new PlacePage("plant", "centrale", List.of("plant-1"), Optional.of("centrale-nucleaire"),
                        Optional.empty()),
                new PlacePage("dock", "port", List.of(), Optional.empty(), Optional.empty())), pages.all());
        assertEquals(List.of("plant-1"), pages.notes());
    }

    @Test
    void readsTheNests() throws IOException
    {
        Pages pages = ShippedFiles.read(m_folder, "notebook.yml", "guide: {}\ncreatures: {}\nplaces: {}\n"
                + "nests: { power-plant: { nest: centrale-nucleaire, sketch: power-plant } }\n", NotebookFile::load);

        assertEquals(List.of(new NestPage("power-plant", "centrale-nucleaire", Optional.of("power-plant"))), pages.all());
    }

    @Test
    void everyShippedNestHasItsPage()
    {
        assertEquals(NestInstaller.SHIPPED.stream().sorted().toList(),
                NotebookFile.load(m_folder, getClass().getClassLoader()).of(NestPage.class).stream().map(NestPage::nest).sorted()
                        .toList());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{ a: {} } | {} | {} | notebook.yml: guide.a.line",
        "{ a: { b: {} } } | {} | {} | notebook.yml: guide.a.b.",
        "{ a: { b: { effects: [wrong] } } } | {} | {} | notebook.yml: guide.a.b.effects has the unknown value wrong",
        "{ a: { b: { blocks: [WRONG] } } } | {} | {} | notebook.yml: guide.a.b.blocks has the unknown value WRONG",
        "{ a: { b: { deeds: [wrong] } } } | {} | {} | notebook.yml: guide.a.b.deeds has the unknown value wrong",
        "{ a: { b: { sounds: [x] } } } | {} | {} | notebook.yml: guide.a.b.sounds",
        "{ Big Name: { b: { worlds: [x] } } } | {} | {} | notebook.yml: guide.Big Name",
        "{} | { a: { creature: X, thresholds: [5, 1] } } | {} | notebook.yml: creatures.a.thresholds",
        "{} | { a: { creature: X, thresholds: [0, 1] } } | {} | notebook.yml: creatures.a.thresholds",
        "{} | { a: { creature: X, thresholds: [2, 2] } } | {} | notebook.yml: creatures.a.thresholds",
        "{} | { a: { thresholds: [1] } } | {} | notebook.yml: creatures.a.creature",
        "{} | { a: { creature: X, thresholds: [1], sketch: Bad } } | {} | notebook.yml: creatures.a.sketch",
        "{} | {} | { a: { notes: [b] } } | notebook.yml: places.a.region",
        "{} | {} | { a: { region: b, notes: [Bad Name] } } | notebook.yml: places.a.notes",
        "{} | {} | { a: { region: b, notes: [c, c] } } | notebook.yml: places.a.notes",
        "{ a: { b: { worlds: [x] } } } | {} | { a: { region: b } } | notebook.yml: places.a is the name of another page"
    })
    void aMistakeNamesTheWrongValue(String _guide, String _creatures, String _places, String _error)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> read(_guide, _creatures, _places));

        assertTrue(error.getMessage().startsWith(_error), error.getMessage());
    }

    @Test
    void everyShippedPageHasItsTexts()
    {
        Pages pages = NotebookFile.load(m_folder, getClass().getClassLoader());
        PageTexts texts = PageTexts.load(m_folder, getClass().getClassLoader(), pages);

        assertEquals("L'infecté", texts.of(pages.of(CreaturePage.class).getFirst(), Language.FRENCH).title());
        assertEquals("The infected", texts.of(pages.of(CreaturePage.class).getFirst(), Language.ENGLISH).title());
    }

    @Test
    void refusesACreatureWithoutASentenceForEachThreshold() throws IOException
    {
        Files.writeString(m_folder.resolve("notebook.yml"),
                "guide: {}\nnests: {}\nplaces: {}\ncreatures: { infected: { creature: Infecte, thresholds: [1, 2, 3, 4] } }\n");
        Pages pages = NotebookFile.load(m_folder, getClass().getClassLoader());

        Exception error = assertThrows(IllegalStateException.class,
                () -> PageTexts.load(m_folder, getClass().getClassLoader(), pages));

        assertTrue(error.getMessage().startsWith("notebook_fr.yml: infected.text"), error.getMessage());
    }
}
