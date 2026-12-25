package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.menu.FactionMenu;
import java.util.Set;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.meta.FireworkMeta;

/**
 * Links the zones to the rest of the game: the save, the end of a faction, the announcement of a capture, and the mast that
 * opens the menu of the faction.
 */
class ZoneListener implements Listener
{
    private static final Set<Material> MAST = Set.of(Material.TARGET, Material.OAK_FENCE, Material.STONE_BRICK_WALL);
    private static final Sound CAPTURED = Sound.sound(Key.key("entity.player.levelup"), Sound.Source.AMBIENT, 1, 1);
    private static final int FIREWORK_HEIGHT = 2;

    private final ZoneFile m_file;
    private final Zones m_zones;
    private final Factions m_factions;
    private final FactionMenu m_menu;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _file     the zones
     * @param _zones    who holds them
     * @param _factions the factions
     * @param _menu     the menu of a faction
     * @param _messages the texts
     */
    ZoneListener(ZoneFile _file, Zones _zones, Factions _factions, FactionMenu _menu, Messages _messages)
    {
        this.m_file = _file;
        this.m_zones = _zones;
        this.m_factions = _factions;
        this.m_menu = _menu;
        this.m_messages = _messages;
    }

    /**
     * Save every zone at the same moment as the treasuries, whoever the save is for.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_zones.save();
    }

    /**
     * Free the zones of a faction that no longer exists.
     *
     * @param _event the end of the faction
     */
    @EventHandler
    public void onDisband(FactionDisbandedEvent _event)
    {
        m_zones.forget(_event.getFaction().id());
    }

    /**
     * Celebrate a capture.
     *
     * @param _event the capture
     */
    @EventHandler
    public void onCapture(ZoneCapturedEvent _event)
    {
        TagResolver values = TagResolver.resolver(ZoneMessage.zone(_event.getZone()),
                FactionTexts.faction(_event.getFaction()));
        for (Player player : Bukkit.getOnlinePlayers())
        {
            m_messages.info(player, ZoneMessage.CAPTURED, values);
            player.playSound(CAPTURED);
        }
        Color color = _event.getFaction().color().dye().getFireworkColor();
        _event.getZone().center().location().ifPresent(center -> launchFirework(center, color));
    }

    /**
     * Open the menu of the faction that owns the zone, when a member uses the mast with an empty hand.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Block block = _event.getClickedBlock();
        if (block == null || !MAST.contains(block.getType()) || !_event.getAction().isRightClick()
                || _event.getHand() != EquipmentSlot.HAND || _event.getItem() != null)
        {
            return;
        }
        Player player = _event.getPlayer();
        m_factions.factionOf(player.getUniqueId()).filter(faction -> m_file.all().stream()
                .filter(zone -> isMast(zone, block)).map(zone -> m_zones.ownerOf(zone.id()))
                .anyMatch(owner -> owner.filter(held -> held.faction() == faction.id()).isPresent()))
                .ifPresent(faction -> m_menu.open(player));
    }

    private static boolean isMast(Zone _zone, Block _block)
    {
        BlockPlace center = _zone.center();
        return _block.getX() == center.x() && _block.getZ() == center.z()
                && _block.getWorld().getName().equals(center.world())
                && Math.abs(_block.getY() - center.y()) <= _zone.value(ZoneValue.HEIGHT);
    }

    private static void launchFirework(Location _center, Color _color)
    {
        _center.getWorld().spawn(_center.add(0, FIREWORK_HEIGHT, 0), Firework.class, firework ->
        {
            FireworkMeta meta = firework.getFireworkMeta();
            meta.addEffect(FireworkEffect.builder().with(FireworkEffect.Type.BALL_LARGE).withColor(_color).withFlicker()
                    .withTrail().build());
            meta.setPower(1);
            firework.setFireworkMeta(meta);
        });
    }
}
