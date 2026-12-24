package fr.byxis.fireland.nest;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.DifficultyBonus;
import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestName;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.definition.Opening;
import fr.byxis.fireland.nest.definition.Signals;
import fr.byxis.fireland.nest.file.NestSettings;
import fr.byxis.fireland.nest.wave.WaveSizes;
import io.papermc.paper.math.Position;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Nests and settings for the tests. This class contains no test.
 */
public final class TestNests
{
    /** The values of the RFC. */
    public static final NestSettings SETTINGS = new NestSettings("essaim", Duration.ofMinutes(15), Duration.ofHours(2),
            Duration.ofMinutes(8), Duration.ofHours(1), Duration.ofDays(7), new WaveSizes(List.of(0.8, 1.2, 1.6, 2.0)),
            "reviveme.revive", Map.of(Difficulty.ESCAPE, new DifficultyBonus(0, 0),
            Difficulty.DEADLY_EMBRACE, new DifficultyBonus(2, 0), Difficulty.BLOOD_MOON, new DifficultyBonus(4, 5)));
    /** The rewards of {@link #nest(String)}. */
    public static final NestReward REWARD = new NestReward(12, 500, "toxic_secretion", "fireland.pet.aberration");

    private static final Opening ALWAYS = new Opening(Set.of(), null);
    private static final Signals SIGNALS = new Signals(Position.block(0, 10, 0), Position.block(1, 10, 0),
            Position.block(2, 10, 0), List.of(Position.block(3, 10, 0), Position.block(4, 10, 0),
            Position.block(5, 10, 0)));

    private TestNests()
    {
    }

    /**
     * Create an open nest without condition.
     *
     * @param _id its identifier
     * @return the nest
     */
    public static Nest nest(String _id)
    {
        return nest(_id, true, ALWAYS, REWARD);
    }

    /**
     * Create a nest with conditions.
     *
     * @param _id         its identifier
     * @param _isOpen     whether the staff opened it
     * @param _opening    when it is open
     * @param _reward     what it gives
     * @param _conditions what the players need
     * @return the nest
     */
    public static Nest nest(String _id, boolean _isOpen, Opening _opening, NestReward _reward,
            EntryCondition... _conditions)
    {
        return new Nest(_id, new NestName(_id + " " + Language.FRENCH, _id + " " + Language.ENGLISH), Material.STONE, 5,
                _isOpen, _opening, List.of(_conditions), _reward, null, Position.fine(0.5, 20, 0.5),
                new Entrance("world", Position.fine(100, 64, 100)), SIGNALS, Map.of());
    }
}
