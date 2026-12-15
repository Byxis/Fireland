package fr.byxis.fireland.progression.quest;

import org.jetbrains.annotations.Nullable;

/**
 * A quest of the day, as the administrators wrote it.
 *
 * @param id        its name in the file, which is also stored for the players
 * @param objective what it asks for
 * @param money     the pocket money it gives
 * @param tokens    the tokens it gives
 * @param next      the part that follows it the next day, or null
 */
public record Quest(String id, Objective objective, int money, int tokens, @Nullable String next)
{
}
