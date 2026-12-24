package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.hub.moderation.sheet.Area;
import fr.byxis.fireland.hub.moderation.sheet.PlayerState;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * States of players, for the tests. This class contains no test.
 */
public final class TestStates
{
    private TestStates()
    {
    }

    /**
     * Describe a player without faction, outside.
     *
     * @param _player     the player, whose health is read
     * @param _isFighting whether they are in combat, for 9 seconds against Carl
     * @return the state
     */
    public static PlayerState of(Player _player, boolean _isFighting)
    {
        return new PlayerState(new PlayerState.Body(_player.getHealth(), 20, 80, Optional.empty(), true, 50),
                new PlayerState.Fight(_isFighting ? Duration.ofSeconds(9) : Duration.ZERO, Optional.of("Carl")),
                new PlayerState.Fortune(BigDecimal.TEN, Optional.empty(), 3, 0), Optional.empty(), Area.OUTSIDE);
    }
}
