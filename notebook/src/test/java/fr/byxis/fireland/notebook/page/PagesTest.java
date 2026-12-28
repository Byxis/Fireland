package fr.byxis.fireland.notebook.page;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PagesTest
{
    private static final Fact INFECTION = new Fact(Fact.Kind.EFFECT, "infested");
    private static final Fact REGION = new Fact(Fact.Kind.REGION, "centrale");
    private static final Fact FIRST_NOTE = new Fact(Fact.Kind.NOTE, "plant-1");
    private static final Fact SECOND_NOTE = new Fact(Fact.Kind.NOTE, "plant-2");
    private static final Fact NEST = new Fact(Fact.Kind.NEST, "centrale-nucleaire");
    private static final GuidePage GUIDE = new GuidePage("infection", List.of(Set.of(INFECTION)));
    private static final CreaturePage CREATURE = new CreaturePage("infected", "Infecte", List.of(1, 25, 100),
            Optional.empty(), Optional.empty());
    private static final CreaturePage BOSS = new CreaturePage("martyr", "Martyr", List.of(1), Optional.of("crypte"),
            Optional.empty());
    private static final PlacePage PLACE = new PlacePage("power-plant", "centrale", List.of("plant-1", "plant-2"),
            Optional.of("centrale-nucleaire"), Optional.empty());
    private static final Pages PAGES = new Pages(List.of(GUIDE, CREATURE, PLACE));

    private static Progress progress(Fact... _facts)
    {
        return new Progress(Map.of(), Set.of(_facts));
    }

    private static Progress kills(int _number)
    {
        return new Progress(Map.of("Infecte", _number), Set.of());
    }

    private static List<PageChange> changes(Progress _before, Fact _fact)
    {
        return PAGES.changes(_before, _before.with(_fact));
    }

    @Test
    void aVictoryCountsTheNestAndItsBoss()
    {
        Pages pages = new Pages(List.of(CREATURE, BOSS));

        assertEquals(List.of(new Fact(Fact.Kind.NEST, "crypte"), new Fact(Fact.Kind.CREATURE, "Martyr")),
                pages.victoryFacts("crypte"));
        assertEquals(List.of(NEST), pages.victoryFacts("centrale-nucleaire"));
    }

    @Test
    void theLastHitOnABossCountsNothingMore()
    {
        Pages pages = new Pages(List.of(CREATURE, BOSS));

        assertEquals(Optional.empty(), pages.killFact("Martyr"));
        assertEquals(Optional.of(new Fact(Fact.Kind.CREATURE, "Infecte")), pages.killFact("Infecte"));
    }

    @Test
    void aNewPlayerKnowsNoPage()
    {
        assertTrue(PAGES.all().stream().noneMatch(page -> page.isKnown(Progress.START)));
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "24, 1", "25, 2", "99, 2", "100, 3", "500, 3"})
    void eachThresholdWritesARemark(int _kills, int _written)
    {
        assertEquals(_written, CREATURE.written(kills(_kills)));
        assertEquals(_written == 3, CREATURE.isComplete(kills(_kills)));
    }

    @Test
    void aGuideWritesEachSentenceAloneInAnyOrder()
    {
        Fact silenced = Fact.of(Deed.FIRED_SILENCED_SHOT);
        GuidePage stealth = new GuidePage("stealth", List.of(Set.of(Fact.of(Deed.FIRED_SHOT)), Set.of(silenced)));

        assertFalse(stealth.isWritten(progress(silenced), 0));
        assertTrue(stealth.isWritten(progress(silenced), 1));
        assertEquals(1, stealth.written(progress(silenced)));
        assertFalse(stealth.isComplete(progress(silenced)));
    }

    @Test
    void namesADeedAsTheFilesDo()
    {
        assertEquals(new Fact(Fact.Kind.DEED, "fired-silenced-shot"), Fact.of(Deed.FIRED_SILENCED_SHOT));
    }

    @Test
    void aPlaceNeedsItsRegionThenItsNotesAndItsNest()
    {
        assertFalse(PLACE.isKnown(progress(FIRST_NOTE, SECOND_NOTE, NEST)));
        assertTrue(PLACE.isKnown(progress(REGION)));
        assertFalse(PLACE.isComplete(progress(REGION, FIRST_NOTE, SECOND_NOTE)));
        assertTrue(PLACE.isComplete(progress(REGION, FIRST_NOTE, SECOND_NOTE, NEST)));
    }

    @Test
    void theFirstKillDiscoversTheCreature()
    {
        assertEquals(List.of(new PageChange(CREATURE, PageChange.Kind.DISCOVERED)),
                changes(Progress.START, new Fact(Fact.Kind.CREATURE, "Infecte")));
    }

    @Test
    void theLastThresholdCompletesThePageOnce()
    {
        Fact kill = new Fact(Fact.Kind.CREATURE, "Infecte");

        assertEquals(List.of(new PageChange(CREATURE, PageChange.Kind.FILLED)), changes(kills(24), kill));
        assertEquals(List.of(new PageChange(CREATURE, PageChange.Kind.COMPLETED)), changes(kills(99), kill));
        assertEquals(List.of(), changes(kills(100), kill));
    }

    @Test
    void aGuideIsDiscoveredButNeverAnnouncedAsComplete()
    {
        assertEquals(List.of(new PageChange(GUIDE, PageChange.Kind.DISCOVERED)), changes(Progress.START, INFECTION));
    }

    @Test
    void aPlaceEnteredAfterEverythingElseIsCompleteAtOnce()
    {
        assertEquals(List.of(new PageChange(PLACE, PageChange.Kind.COMPLETED)),
                changes(progress(FIRST_NOTE, SECOND_NOTE, NEST), REGION));
    }

    @Test
    void keepsOnlyWhatCanFillAPage()
    {
        assertTrue(PAGES.isUseful(REGION));
        assertTrue(PAGES.isUseful(new Fact(Fact.Kind.NOTE, "lost")));
        assertTrue(PAGES.isUseful(new Fact(Fact.Kind.CREATURE, "Other")));
        assertFalse(PAGES.isUseful(new Fact(Fact.Kind.REGION, "other")));
        assertFalse(PAGES.isUseful(new Fact(Fact.Kind.EFFECT, "speed")));
        assertFalse(PAGES.isUseful(new Fact(Fact.Kind.NEST, "other")));
    }

    @Test
    void aNestIsDiscoveredAtTheStartAndCompleteWithAVictory()
    {
        NestPage page = new NestPage("crypt", "crypte", Optional.empty());
        Progress started = Progress.START.with(new Fact(Fact.Kind.NEST_STARTED, "crypte"));

        assertFalse(page.isKnown(Progress.START));
        assertTrue(page.isKnown(started));
        assertFalse(page.isComplete(started));
        assertTrue(page.isComplete(Progress.START.with(new Fact(Fact.Kind.NEST, "crypte"))));
        assertFalse(page.uses(new Fact(Fact.Kind.NEST_STARTED, "abysses")));
    }
}
