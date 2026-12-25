package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/**
 * Prepares the updates of the real map. Nothing changes there before the next start. Call every method on the main thread.
 */
public class MapUpdates
{
    private final UpdateFiles m_files;
    private final MapZones m_zones;
    private final Predicate<String> m_isBusy;
    private final UpdatedMap m_map;
    private final Supplier<UpdateState> m_state;
    private final Messages m_messages;

    /**
     * Create the preparation.
     *
     * @param _files    the folder of the updates
     * @param _zones    every zone
     * @param _isBusy   tells if a zone is being read, by its name
     * @param _map      the real map
     * @param _state    tells what happened to the map at this start
     * @param _messages the texts
     */
    public MapUpdates(UpdateFiles _files, MapZones _zones, Predicate<String> _isBusy, UpdatedMap _map,
                      Supplier<UpdateState> _state, Messages _messages)
    {
        this.m_files = _files;
        this.m_zones = _zones;
        this.m_isBusy = _isBusy;
        this.m_map = _map;
        this.m_state = _state;
        this.m_messages = _messages;
    }

    /**
     * Insert the name of an update in a text.
     *
     * @param _name the name
     * @return the placeholder {@code update}
     */
    static TagResolver placeholder(String _name)
    {
        return Placeholder.unparsed("update", _name);
    }

    /**
     * Prepare an update with every approved zone.
     *
     * @param _sender the reviewer
     * @param _name   the name of the update
     */
    public void publish(CommandSender _sender, String _name)
    {
        if (isPlanned(_sender))
        {
            return;
        }
        List<String> zones = m_zones.approved();
        Optional<String> busy = zones.stream().filter(m_isBusy).findFirst();
        if (!PlannedUpdate.isName(_name))
        {
            m_messages.error(_sender, HubMessage.UPDATE_NAME);
        }
        else if (m_files.exists(_name))
        {
            m_messages.error(_sender, HubMessage.UPDATE_EXISTS, placeholder(_name));
        }
        else if (zones.isEmpty())
        {
            m_messages.error(_sender, HubMessage.UPDATE_EMPTY);
        }
        else if (busy.isPresent())
        {
            m_messages.error(_sender, HubMessage.ZONE_BUSY, MapZone.placeholder(busy.get()));
        }
        else
        {
            m_files.create(_name, zones);
            m_files.plan(new PlannedUpdate(_name, false));
            m_messages.success(_sender, HubMessage.UPDATE_PLANNED, placeholder(_name),
                    Placeholder.unparsed("zones", String.join(", ", zones)));
        }
    }

    private boolean isPlanned(CommandSender _sender)
    {
        Optional<PlannedUpdate> next = m_files.next();
        next.ifPresent(update -> m_messages.error(_sender, HubMessage.UPDATE_ALREADY, placeholder(update.name())));
        return next.isPresent();
    }

    /**
     * Forget what the next start had to do. The zones stay approved. An update that has begun must end, because the map may be half
     * changed, and only its files know what was there before.
     *
     * @param _sender the reviewer
     */
    public void cancel(CommandSender _sender)
    {
        Optional<PlannedUpdate> next = m_files.next();
        if (next.isEmpty())
        {
            m_messages.error(_sender, HubMessage.UPDATE_NONE);
            return;
        }
        if (!m_state.get().isOpen())
        {
            m_messages.error(_sender, HubMessage.UPDATE_BEGUN, placeholder(next.get().name()));
            return;
        }
        m_files.forget(next.get(), false);
        m_messages.success(_sender, HubMessage.UPDATE_CANCELED, placeholder(next.get().name()));
    }

    /**
     * Prepare the return to the map before the last update. An undo cannot be undone.
     *
     * @param _sender the reviewer
     */
    public void undo(CommandSender _sender)
    {
        if (isPlanned(_sender))
        {
            return;
        }
        Optional<PlannedUpdate> last = m_map.last().filter(update -> !update.isUndo() && m_files.exists(update.name()));
        if (last.isEmpty())
        {
            m_messages.error(_sender, HubMessage.UPDATE_NO_UNDO);
            return;
        }
        m_files.plan(new PlannedUpdate(last.get().name(), true));
        m_messages.success(_sender, HubMessage.UPDATE_UNDO_PLANNED, placeholder(last.get().name()));
    }
}
