package fr.byxis.fireland.progression.nation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.progression.config.ShippedFiles;
import java.io.IOException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class NationRulesTest
{
    private static final String VALID = """
            discount-per-rank: 5
            ranks:
              state: [1, 10, 20, 30]
              outcasts: [1, 2, 3, 4]
            change:
              0: { tokens: 1, money: 10 }
              1: { tokens: 2, money: 20 }
              2: { tokens: 3, money: 30 }
              3: { tokens: 4, money: 40 }
              4: { tokens: 5, money: 50 }
            """;

    @TempDir
    private Path m_folder;

    private NationRules load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, "nations.yml", _content, NationRules::load);
    }

    private NationRules loadShipped()
    {
        return NationRules.load(m_folder, getClass().getClassLoader());
    }

    @ParameterizedTest
    @CsvSource({"STATE, 0, 0", "STATE, 1, 1", "STATE, 1499, 1", "STATE, 1500, 2", "STATE, 4999, 2", "STATE, 5000, 3",
        "STATE, 9999, 3", "STATE, 10000, 4", "STATE, 50000, 4", "OUTCASTS, 0, 0", "OUTCASTS, 1, 1", "OUTCASTS, 59, 1",
        "OUTCASTS, 60, 2", "OUTCASTS, 149, 2", "OUTCASTS, 150, 3", "OUTCASTS, 299, 3", "OUTCASTS, 300, 4",
        "NEUTRAL, 10000, 0"})
    void theKillsGiveTheRank(Nation _nation, int _kills, int _rank)
    {
        assertEquals(_rank, loadShipped().rankOf(new Allegiance(_nation, _kills, ChoiceRight.NONE)));
    }

    @Test
    void tellsTheKillsOfTheNextRank()
    {
        NationRules rules = loadShipped();

        assertEquals(1500, rules.killsOfNextRank(new Allegiance(Nation.STATE, 1, ChoiceRight.NONE)).orElseThrow());
        assertTrue(rules.killsOfNextRank(new Allegiance(Nation.STATE, 10_000, ChoiceRight.NONE)).isEmpty());
        assertTrue(rules.killsOfNextRank(new Allegiance(Nation.NEUTRAL, 0, ChoiceRight.NONE)).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"STATE, 5000, STATE, 850", "STATE, 5000, OUTCASTS, 1150", "STATE, 5000, NEUTRAL, 1000",
        "STATE, 0, OUTCASTS, 1000", "OUTCASTS, 300, OUTCASTS, 800", "OUTCASTS, 300, STATE, 1200",
        "NEUTRAL, 0, STATE, 1000"})
    void theRankChangesThePrices(Nation _nation, int _kills, Nation _merchant, double _price)
    {
        Allegiance allegiance = new Allegiance(_nation, _kills, ChoiceRight.NONE);

        assertEquals(_price, loadShipped().priceFor(allegiance, _merchant, 1000), 0.001);
    }

    @Test
    void theRankGivesThePriceOfAChange()
    {
        NationRules rules = loadShipped();

        assertEquals(new ChangePrice(5, 1000), rules.changePrice(new Allegiance(Nation.NEUTRAL, 0, ChoiceRight.NONE)));
        assertEquals(new ChangePrice(25, 10_000), rules.changePrice(new Allegiance(Nation.OUTCASTS, 300, ChoiceRight.NONE)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            [1, 10, 20, 30]      | [1, 10, 20]     | ranks.state
            [1, 10, 20, 30]      | [1, 20, 10, 30] | ranks.state
            [1, 10, 20, 30]      | [0, 10, 20, 30] | ranks.state
            [1, 10, 20, 30]      | [1, 10, a, 30]  | ranks.state
            outcasts:            | neutral:        | ranks.neutral
            discount-per-rank: 5 | discount-per-rank: 30 | discount-per-rank
            tokens: 5            | tokens: -5      | change.4.tokens
            tokens: 5            | tokens: 0       | change.4.tokens
            4: {                 | 5: {            | change.5
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("nations.yml: " + _expected), error.getMessage());
    }
}
