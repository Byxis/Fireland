package fr.byxis.fireland.faction.zone;

import java.time.Duration;

/**
 * What is the same for every zone.
 *
 * @param schedule      when a capture can start
 * @param playerLevel   the level that a player needs to capture
 * @param nearBlocks    how far from a zone a player still sees its capture and helps in it
 * @param travelSeconds how long a player waits before the teleport
 * @param cooldown      the time between two teleports of a player
 */
record ZoneSettings(CaptureSchedule schedule, int playerLevel, int nearBlocks, int travelSeconds, Duration cooldown)
{
}
