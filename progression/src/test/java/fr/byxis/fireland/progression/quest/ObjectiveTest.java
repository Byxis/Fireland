package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.common.place.BlockPlace;
import java.util.List;
import java.util.stream.Stream;
import org.bukkit.Material;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class ObjectiveTest
{
    private static final BlockPlace RADIO = new BlockPlace("world", -708, 111, -424);
    private static final List<QuestAction> ACTIONS = List.of(
            new QuestAction.Kill("Infecte"),
            new QuestAction.UseBlock(Material.CHEST, new BlockPlace("world", 1, 2, 3)),
            new QuestAction.UseBlock(Material.JUKEBOX, RADIO),
            new QuestAction.EnterRegion("hospital"),
            new QuestAction.Craft(2),
            new QuestAction.Buy(30),
            new QuestAction.Sell(40));

    private static Stream<Arguments> objectives()
    {
        return Stream.of(
                Arguments.of(new KillObjective("Infecte", 20), List.of(1, 0, 0, 0, 0, 0, 0)),
                Arguments.of(new KillObjective("Exploseur", 20), List.of(0, 0, 0, 0, 0, 0, 0)),
                Arguments.of(new BlockObjective(Material.CHEST, 40), List.of(0, 1, 0, 0, 0, 0, 0)),
                Arguments.of(new PlaceObjective(RADIO), List.of(0, 0, 1, 0, 0, 0, 0)),
                Arguments.of(new RegionObjective("hospital"), List.of(0, 0, 0, 1, 0, 0, 0)),
                Arguments.of(new CraftObjective(5), List.of(0, 0, 0, 0, 2, 0, 0)),
                Arguments.of(new BuyObjective(500), List.of(0, 0, 0, 0, 0, 30, 0)),
                Arguments.of(new SellObjective(500), List.of(0, 0, 0, 0, 0, 0, 40)));
    }

    @ParameterizedTest
    @MethodSource("objectives")
    void countsOnlyItsOwnAction(Objective _objective, List<Integer> _expected)
    {
        assertEquals(_expected, ACTIONS.stream().map(_objective::count).toList());
    }
}
