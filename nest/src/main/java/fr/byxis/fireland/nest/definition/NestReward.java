package fr.byxis.fireland.nest.definition;

import org.jetbrains.annotations.Nullable;

/**
 * What each member receives after a success, besides the chests.
 *
 * @param tokens     the tokens, once a week
 * @param experience the experience, once a week
 * @param item       the identifier of the trophy in the catalog, once a week, or null
 * @param pet        the permission of the pet, given once, or null
 */
public record NestReward(int tokens, int experience, @Nullable String item, @Nullable String pet)
{
}
