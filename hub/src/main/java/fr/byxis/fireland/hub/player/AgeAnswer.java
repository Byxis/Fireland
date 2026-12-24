package fr.byxis.fireland.hub.player;

import java.time.Instant;

/**
 * What a player said about their age. Neither the age nor the date of birth is known.
 *
 * @param isOldEnough whether they have the minimum age
 * @param date        when they answered
 */
public record AgeAnswer(boolean isOldEnough, Instant date)
{
}
