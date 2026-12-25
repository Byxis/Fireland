package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.building.BuildMode;
import fr.byxis.fireland.hub.map.Area;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.MapZones;
import fr.byxis.fireland.hub.map.ZoneEditor;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.Nullable;

/**
 * Lets the builders choose the corners of a zone with two clicks, near or far, without WorldEdit.
 */
public class ZoneSketches
{
    private static final int REACH = 160;
    private static final int HOTBAR = 9;

    private final NamespacedKey m_key;
    private final BuildMode m_mode;
    private final MapZones m_zones;
    private final ZoneEditor m_editor;
    private final ZoneQuestions m_questions;
    private final Function<Player, Optional<Block>> m_target;
    private final Messages m_messages;
    private final Map<UUID, Sketch> m_sketches = new HashMap<>();

    /**
     * Create the choice of the corners.
     *
     * @param _plugin    the plugin that marks the tool
     * @param _mode      tells who builds
     * @param _zones     every zone
     * @param _editor    creates and resizes the zones
     * @param _questions asks the name of a new zone
     * @param _target    finds the block that a builder looks at
     * @param _messages  the texts
     */
    ZoneSketches(Plugin _plugin, BuildMode _mode, MapZones _zones, ZoneEditor _editor, ZoneQuestions _questions,
                 Function<Player, Optional<Block>> _target, Messages _messages)
    {
        this.m_key = new NamespacedKey(_plugin, "zone-corners");
        this.m_mode = _mode;
        this.m_zones = _zones;
        this.m_editor = _editor;
        this.m_questions = _questions;
        this.m_target = _target;
        this.m_messages = _messages;
    }

    /**
     * Find the block that a player looks at, near or far.
     *
     * @param _player the player
     * @return the block, or empty if they look at the sky
     */
    static Optional<Block> lookAt(Player _player)
    {
        return Optional.ofNullable(_player.getTargetBlockExact(REACH));
    }

    /**
     * Give the tool to a builder, who starts with the first corner.
     *
     * @param _player the builder
     * @param _zone   the name of the zone to resize, or null to create one
     */
    void start(Player _player, @Nullable String _zone)
    {
        m_sketches.put(_player.getUniqueId(), new Sketch(_zone, null));
        PlayerInventory inventory = _player.getInventory();
        takeTool(inventory);
        int slot = IntStream.range(0, HOTBAR).filter(index -> isFree(inventory.getItem(index))).findFirst()
                .orElse(inventory.getHeldItemSlot());
        ItemStack tool = MenuIcon.of(Material.DEBUG_STICK, m_messages.text(_player, MapZoneMessage.TOOL),
                m_messages.text(_player, MapZoneMessage.TOOL_HELP));
        tool.editMeta(meta -> meta.getPersistentDataContainer().set(m_key, PersistentDataType.BOOLEAN, true));
        inventory.setItem(slot, tool);
        inventory.setHeldItemSlot(slot);
        showHint(_player);
    }

    /**
     * Tell if an item is the tool.
     *
     * @param _item the item in the hand of a player
     * @return whether a click chooses a corner
     */
    boolean isTool(@Nullable ItemStack _item)
    {
        return _item != null && _item.getPersistentDataContainer().has(m_key);
    }

    /**
     * Choose the corner that a builder looks at. The game repeats a long click, so the same block again changes nothing.
     *
     * @param _player the builder
     */
    void click(Player _player)
    {
        if (!m_mode.isInside(_player))
        {
            return;
        }
        Optional<Block> target = m_target.apply(_player);
        if (target.isEmpty())
        {
            m_messages.error(_player, MapZoneMessage.NO_BLOCK);
            return;
        }
        Corner corner = Corner.of(target.get());
        Sketch sketch = m_sketches.getOrDefault(_player.getUniqueId(), new Sketch(null, null));
        if (sketch.first() == null)
        {
            m_sketches.put(_player.getUniqueId(), new Sketch(sketch.zone(), corner));
            showHint(_player);
        }
        else if (!corner.equals(sketch.first()))
        {
            m_sketches.put(_player.getUniqueId(), new Sketch(sketch.zone(), null));
            finish(_player, sketch.zone(), sketch.first().to(corner));
        }
    }

    private void finish(Player _player, @Nullable String _zone, Area _area)
    {
        if (_zone == null)
        {
            if (m_editor.accepts(_player, "", _area))
            {
                askName(_player, "", null, _area);
            }
            return;
        }
        Optional<MapZone> zone = m_zones.find(_zone);
        if (zone.isEmpty() || m_editor.accepts(_player, _zone, _area))
        {
            zone.ifPresent(found -> m_editor.resize(_player, found, _area));
            stop(_player);
        }
    }

    private void askName(Player _player, String _typed, @Nullable HubMessage _problem, Area _area)
    {
        m_questions.askName(_player, _typed, _problem, text ->
        {
            String name = MapZone.nameFrom(text);
            m_editor.findNameProblem(name).ifPresentOrElse(problem -> askName(_player, text, problem, _area), () ->
            {
                stop(_player);
                m_editor.create(_player, name, _area);
            });
        });
    }

    /**
     * Forget the corner of a player and take the tool back.
     *
     * @param _player the player
     */
    void stop(Player _player)
    {
        m_sketches.remove(_player.getUniqueId());
        takeTool(_player.getInventory());
    }

    /**
     * Get the limits that a builder would choose with a click now.
     *
     * @param _player the builder
     * @return the limits, or empty before the first corner
     */
    public Optional<Area> areaOf(Player _player)
    {
        return find(_player).map(Sketch::first)
                .flatMap(first -> m_target.apply(_player).map(target -> first.to(Corner.of(target))));
    }

    /**
     * Get what a builder must do now.
     *
     * @param _player the builder
     * @return the text for the line above the hotbar, or empty if they do not choose any corner
     */
    public Optional<Component> hintFor(Player _player)
    {
        return find(_player).map(sketch -> m_messages.text(_player,
                sketch.first() == null ? MapZoneMessage.FIRST_CORNER : MapZoneMessage.SECOND_CORNER));
    }

    private void showHint(Player _player)
    {
        hintFor(_player).ifPresent(_player::sendActionBar);
    }

    private Optional<Sketch> find(Player _player)
    {
        return Optional.ofNullable(m_sketches.get(_player.getUniqueId()))
                .filter(sketch -> isTool(_player.getInventory().getItemInMainHand()));
    }

    private static boolean isFree(@Nullable ItemStack _item)
    {
        return _item == null || _item.isEmpty();
    }

    private void takeTool(PlayerInventory _inventory)
    {
        for (int slot = 0; slot < _inventory.getSize(); slot++)
        {
            if (isTool(_inventory.getItem(slot)))
            {
                _inventory.setItem(slot, null);
            }
        }
    }

    private record Corner(int x, int z)
    {
        private static Corner of(Block _block)
        {
            return new Corner(_block.getX(), _block.getZ());
        }

        private Area to(Corner _other)
        {
            return new Area(Math.min(x, _other.x), Math.min(z, _other.z), Math.max(x, _other.x), Math.max(z, _other.z));
        }
    }

    private record Sketch(@Nullable String zone, @Nullable Corner first)
    {
    }
}
