package fr.byxis.fireland.progression.nation;

import java.util.Optional;
import org.jetbrains.annotations.Nullable;

/**
 * The side of a player, or of a merchant.
 */
public enum Nation
{
    /** Fights the infected. */
    STATE(Enemy.INFECTED),
    /** Fights the other players. */
    OUTCASTS(Enemy.PLAYER),
    /** No side: no rank, and no change in the prices. */
    NEUTRAL(null);

    private final @Nullable Enemy m_enemy;

    Nation(@Nullable Enemy _enemy)
    {
        this.m_enemy = _enemy;
    }

    /**
     * Get who the members kill to reach the next rank.
     *
     * @return the enemy, or empty for a side without ranks
     */
    public Optional<Enemy> enemy()
    {
        return Optional.ofNullable(m_enemy);
    }
}
