package fr.byxis.fireland.nest.definition;

import java.time.Duration;

/**
 * What happens at the end of a wave.
 */
public sealed interface WaveAction
{
    /**
     * A command of the console.
     *
     * @param line the command, without slash
     */
    record Command(String line) implements WaveAction
    {
    }

    /**
     * A wait before the next action.
     *
     * @param length how long
     */
    record Pause(Duration length) implements WaveAction
    {
    }
}
