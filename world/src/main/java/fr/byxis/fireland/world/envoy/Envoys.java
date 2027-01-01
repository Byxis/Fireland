package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.world.EnvoySettings;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.stash.Find;
import fr.byxis.fireland.world.stash.StashContents;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.ToIntFunction;
import java.util.logging.Logger;
import java.util.random.RandomGenerator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Server;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * The supply drop: when it appears, who opens it and when it disappears. There is one at a time. It is saved with the world,
 * like the inventories, so a crash brings both back to the same moment. Call every method on the main thread.
 */
public class Envoys
{
    /** The time between two checks of the clock. */
    public static final long PERIOD_TICKS = 20;
    /** The time between two steps of the fall and of the smoke, short enough for both to look smooth. */
    public static final long ANIMATION_PERIOD_TICKS = 4;
    /** How long the crate falls before it can be opened. */
    public static final Duration FALL = Duration.ofSeconds(20);

    private static final Duration SMOKE_RISE = Duration.ofSeconds(30);

    private static final int PERCENT = 100;
    private static final String PLAYER = "%player%";

    private final Dependencies m_dependencies;
    private final EnvoySettings m_settings;
    private final EnvoyPlaces m_places;
    private final EnvoyClock m_clock;
    private final Crate m_crate;
    private @Nullable Drop m_drop;
    private Instant m_lastCheck;
    private boolean m_isChanged;

    /**
     * Create the drop, without reading the saved one.
     *
     * @param _settings     when, what and for whom
     * @param _places       where a drop can appear
     * @param _dependencies what the drop needs from the server and the other parts
     */
    public Envoys(EnvoySettings _settings, EnvoyPlaces _places, Dependencies _dependencies)
    {
        this.m_dependencies = _dependencies;
        this.m_settings = _settings;
        this.m_places = _places;
        this.m_clock = new EnvoyClock(_settings.time(), _settings.announcements());
        this.m_crate = new Crate(_settings.block());
        this.m_lastCheck = _dependencies.clock().instant();
    }

    /**
     * What the drop needs from the server and the other parts.
     *
     * @param server     gives the worlds and the players
     * @param items      creates the content
     * @param messages   the texts
     * @param store      keeps the drop between two starts
     * @param background writes off the main thread
     * @param clock      the current time
     * @param random     draws the places and the content
     * @param level      gives the level of a player
     * @param console    runs a command
     * @param saveServer saves the world and the inventories soon
     * @param logger     the log of the plugin
     */
    public record Dependencies(Server server, ItemCatalog items, Messages messages, EnvoyStore store,
                               Background background, InstantSource clock, RandomGenerator random,
                               ToIntFunction<Player> level, Consumer<String> console, Runnable saveServer, Logger logger)
    {
    }

    private record Drop(BlockPlace place, EnvoyKind kind, Instant endsAt, boolean isClaimed, EnvoyChest chest)
    {
        private Drop claimed()
        {
            return new Drop(place, kind, endsAt, true, chest);
        }
    }

    /**
     * Bring back the drop of before the restart. Call it once, when the plugin starts.
     */
    public void load()
    {
        m_dependencies.store().find().ifPresent(saved ->
        {
            EnvoyChest chest = newChest();
            chest.getInventory().setContents(ItemStack.deserializeItemsFromBytes(saved.content()));
            m_drop = new Drop(saved.place(), saved.kind(), saved.endsAt(), saved.isClaimed(), chest);
        });
    }

    /**
     * Announce, make appear and remove the drop, as the time passes.
     */
    public void tick()
    {
        Instant now = m_dependencies.clock().instant();
        Instant previous = m_lastCheck;
        m_lastCheck = now;
        m_clock.announcementBetween(previous, now).ifPresent(this::announce);
        m_clock.dropBetween(previous, now).ifPresent(kind ->
        {
            if (kind == EnvoyKind.SATURDAY)
            {
                start(kind);
            }
            else
            {
                startWeekDay();
            }
        });
        if (m_drop == null)
        {
            return;
        }
        if (!now.isBefore(m_drop.endsAt()) || m_drop.chest().getInventory().isEmpty())
        {
            end();
        }
        else
        {
            animate();
        }
    }

    /**
     * Make the crate fall, then show the smoke, which takes a few seconds to rise once the crate is on the ground.
     */
    public void animate()
    {
        if (m_drop == null)
        {
            return;
        }
        Duration age = Duration.between(landingOf(m_drop), m_dependencies.clock().instant());
        if (age.isNegative())
        {
            m_crate.fall(m_drop.place(), m_drop.kind(), (double) -age.toMillis() / FALL.toMillis());
        }
        else
        {
            m_crate.stand(m_drop.place(), m_drop.kind());
            m_crate.smoke(m_drop.place(), (double) age.toMillis() / SMOKE_RISE.toMillis());
        }
    }

    boolean startWeekDay()
    {
        return start(m_dependencies.random().nextBoolean() ? EnvoyKind.DAILY : EnvoyKind.AMMO);
    }

    boolean start(EnvoyKind _kind)
    {
        end();
        Optional<BlockPlace> place = drawPlace();
        if (place.isEmpty())
        {
            m_dependencies.logger().warning("No supply drop: " + EnvoyPlaces.FILE + " has no empty place in a loaded world");
            return false;
        }
        EnvoyChest chest = newChest();
        fill(chest.getInventory(), m_settings.loot().get(_kind));
        if (chest.getInventory().isEmpty())
        {
            m_dependencies.logger().severe(EnvoySettings.FILE + ": no item of the drop can be created");
            return false;
        }
        Instant end = m_dependencies.clock().instant().plus(FALL).plus(m_settings.lifetime());
        m_drop = new Drop(place.get(), _kind, end, false, chest);
        animate();
        markChanged();
        save();
        broadcast(_kind == EnvoyKind.SATURDAY ? WorldMessage.ENVOY_BIG_APPEARED : WorldMessage.ENVOY_APPEARED, place.get());
        return true;
    }

    boolean isCrate(BlockPlace _place)
    {
        return m_drop != null && m_drop.place().equals(_place);
    }

    void open(Player _player)
    {
        if (m_drop == null || m_dependencies.clock().instant().isBefore(landingOf(m_drop)))
        {
            return;
        }
        if (m_dependencies.level().applyAsInt(_player) < m_settings.level())
        {
            m_dependencies.messages().error(_player, WorldMessage.ENVOY_LEVEL,
                    Placeholders.number("level", m_settings.level()));
            return;
        }
        if (!m_drop.isClaimed())
        {
            claim(_player);
        }
        _player.openInventory(m_drop.chest().getInventory());
    }

    void markChanged()
    {
        m_isChanged = true;
    }

    /**
     * Save the drop as it is now, if it changed. The next save tries again after a failure.
     */
    public void save()
    {
        if (!m_isChanged)
        {
            return;
        }
        m_isChanged = false;
        Optional<SavedDrop> saved = Optional.ofNullable(m_drop).map(drop -> new SavedDrop(drop.place(), drop.kind(),
                drop.endsAt(), drop.isClaimed(),
                ItemStack.serializeItemsAsBytes(drop.chest().getInventory().getContents())));
        m_dependencies.background().run(() -> m_dependencies.store().replace(saved), () ->
        {
        }, () -> m_isChanged = true);
    }

    /**
     * Save the drop and remove what is not a block. The drop comes back at the next start.
     */
    public void stop()
    {
        save();
        m_crate.hide();
    }

    private void claim(Player _player)
    {
        m_drop = m_drop.claimed();
        markChanged();
        m_settings.loot().get(m_drop.kind()).commands()
                .forEach(command -> m_dependencies.console().accept(command.replace(PLAYER, _player.getName())));
        m_dependencies.saveServer().run();
    }

    private void end()
    {
        if (m_drop == null)
        {
            return;
        }
        new ArrayList<>(m_drop.chest().getInventory().getViewers()).forEach(HumanEntity::closeInventory);
        m_crate.remove(m_drop.place());
        m_drop = null;
        markChanged();
    }

    private Instant landingOf(Drop _drop)
    {
        return _drop.endsAt().minus(m_settings.lifetime());
    }

    private Optional<BlockPlace> drawPlace()
    {
        List<BlockPlace> free = m_places.all().stream().filter(this::isFree).toList();
        return free.isEmpty() ? Optional.empty() : Optional.of(free.get(m_dependencies.random().nextInt(free.size())));
    }

    private boolean isFree(BlockPlace _place)
    {
        return _place.location().filter(location -> location.getBlock().isEmpty()).isPresent();
    }

    private EnvoyChest newChest()
    {
        return new EnvoyChest(m_dependencies.messages().textInEveryLanguage(WorldMessage.ENVOY_TITLE));
    }

    private void fill(Inventory _inventory, EnvoyLoot _loot)
    {
        for (int lot = 0; lot < _loot.lots(); lot++)
        {
            add(_inventory, _loot.finds());
        }
        if (m_dependencies.random().nextInt(PERCENT) < _loot.rareChance())
        {
            add(_inventory, _loot.rare());
        }
        scatter(_inventory);
    }

    private void add(Inventory _inventory, List<Find> _finds)
    {
        new StashContents(_finds, m_dependencies.items(), m_dependencies.random()).draw().ifPresent(content ->
                _inventory.addItem(content.items().toArray(ItemStack[]::new)));
    }

    private void scatter(Inventory _inventory)
    {
        ItemStack[] slots = _inventory.getContents();
        for (int last = slots.length - 1; last > 0; last--)
        {
            int other = m_dependencies.random().nextInt(last + 1);
            ItemStack moved = slots[last];
            slots[last] = Objects.requireNonNullElse(slots[other], ItemStack.empty());
            slots[other] = Objects.requireNonNullElse(moved, ItemStack.empty());
        }
        _inventory.setContents(slots);
    }

    private void announce(Duration _before)
    {
        String time = _before.toSeconds() >= 60 ? _before.toMinutes() + " min" : _before.toSeconds() + " s";
        m_dependencies.server().getOnlinePlayers().forEach(player -> m_dependencies.messages()
                .info(player, WorldMessage.ENVOY_SOON, Placeholder.unparsed("time", time)));
    }

    private void broadcast(WorldMessage _message, BlockPlace _place)
    {
        m_dependencies.server().getOnlinePlayers().forEach(player -> m_dependencies.messages().info(player, _message,
                Placeholders.number("x", _place.x()), Placeholders.number("y", _place.y()),
                Placeholders.number("z", _place.z())));
    }
}
