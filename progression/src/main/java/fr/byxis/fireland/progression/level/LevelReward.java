package fr.byxis.fireland.progression.level;

import org.jetbrains.annotations.Nullable;

/**
 * What a player takes once for a level.
 *
 * @param money  the pocket money
 * @param tokens the tokens
 * @param item   the identifier of an item, or null
 * @param pet    the permission that gives a pet, or null
 */
public record LevelReward(int money, int tokens, @Nullable String item, @Nullable String pet)
{
}
