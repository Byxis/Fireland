package fr.byxis.fireland.core.event;

import org.bukkit.event.Event;

/**
 * Announce to the other modules that something happened. The services use it instead of the server, so a test can check
 * what they announce.
 */
@FunctionalInterface
public interface EventPublisher
{
    /**
     * Publish an event to every listener. Call it on the main thread, after the change succeeded.
     *
     * @param _event what happened
     */
    void publish(Event _event);
}
