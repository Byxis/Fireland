package fr.byxis.fireland.nest.reward;

import org.jetbrains.annotations.Nullable;

/**
 * What a player really received after a success.
 *
 * @param tokens     the tokens, or 0
 * @param experience the points of experience, before the booster, or 0
 * @param item       the identifier of the trophy, or null
 * @param pet        the permission of the pet, or null
 */
public record GivenReward(int tokens, int experience, @Nullable String item, @Nullable String pet)
{
}
