package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.place.BlockPlace;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class QuestProgressTest
{
    private static final QuestAction KILL = new QuestAction.Kill("Infecte");

    private static QuestAction open(int _x)
    {
        return new QuestAction.UseBlock(Material.CHEST, new BlockPlace("world", _x, 0, 0));
    }

    @Test
    void finishesWhenTheTargetIsReached()
    {
        Objective twoKills = new KillObjective("Infecte", 2);

        QuestProgress first = QuestProgress.start("massacre").advance(twoKills, KILL);
        QuestProgress second = first.advance(twoKills, KILL);

        assertFalse(first.isFinished());
        assertEquals(1, first.amount());
        assertTrue(second.isFinished());
        assertSame(second, second.advance(twoKills, KILL));
    }

    @Test
    void neverShowsMoreThanTheTarget()
    {
        QuestProgress progress = QuestProgress.start("trade").advance(new BuyObjective(500), new QuestAction.Buy(900));

        assertEquals(500, progress.amount());
    }

    @Test
    void countsTheSameBlockOnce()
    {
        Objective twoChests = new BlockObjective(Material.CHEST, 2);

        QuestProgress again = QuestProgress.start("chests").advance(twoChests, open(1)).advance(twoChests, open(1));

        assertEquals(1, again.amount());
        assertTrue(again.advance(twoChests, open(2)).isFinished());
    }

    @Test
    void forgetsTheBlocksWhenItIsFinished()
    {
        QuestProgress progress = QuestProgress.start("chests").advance(new BlockObjective(Material.CHEST, 1), open(1));

        assertTrue(progress.blocks().isEmpty());
    }
}
