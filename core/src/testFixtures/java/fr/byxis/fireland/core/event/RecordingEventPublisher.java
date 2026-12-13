package fr.byxis.fireland.core.event;

import java.util.ArrayList;
import java.util.List;
import org.bukkit.event.Event;

/**
 * Keep the published events, so a test can check what a service announced. This class contains no test.
 */
public class RecordingEventPublisher implements EventPublisher
{
    private final List<Event> m_events = new ArrayList<>();

    @Override
    public void publish(Event _event)
    {
        m_events.add(_event);
    }

    /**
     * Get the published events.
     *
     * @return a copy of the list, from the first event to the last
     */
    public List<Event> events()
    {
        return List.copyOf(m_events);
    }
}
