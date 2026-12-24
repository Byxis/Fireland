package fr.byxis.fireland.faction.bunker;

import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * A player in a bunker.
 *
 * @param faction the faction that owns the bunker
 * @param host    who invited the player, the player themselves if the staff invited them, or null for a member or for
 *                the staff
 */
public record Visit(int faction, @Nullable UUID host)
{
}
