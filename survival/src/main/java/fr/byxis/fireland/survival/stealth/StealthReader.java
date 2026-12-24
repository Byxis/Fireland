package fr.byxis.fireland.survival.stealth;

import fr.byxis.fireland.items.ItemCatalog;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.PlayerInventory;

/**
 * Read in the game how well a player is hidden, at the moment of the question.
 */
public class StealthReader
{
    private static final Material LAMP_ON = Material.END_ROD;

    private final StealthRules m_rules;
    private final StealthSettings.Camouflage m_camouflage;
    private final Traces m_traces;
    private final ItemCatalog m_items;
    private final Supplier<Season> m_season;

    /**
     * Create the reader.
     *
     * @param _rules      the rules
     * @param _camouflage what hides
     * @param _traces     the last actions of the players
     * @param _items      recognizes the camouflage
     * @param _season     gives the current season
     */
    public StealthReader(StealthRules _rules, StealthSettings.Camouflage _camouflage, Traces _traces, ItemCatalog _items,
                         Supplier<Season> _season)
    {
        this.m_rules = _rules;
        this.m_camouflage = _camouflage;
        this.m_traces = _traces;
        this.m_items = _items;
        this.m_season = _season;
    }

    /**
     * Tell how well a player is hidden now.
     *
     * @param _player the player
     * @return their stealth
     */
    public Stealth read(Player _player)
    {
        UUID id = _player.getUniqueId();
        Posture posture = new Posture(m_traces.isFresh(id, Trace.MOVE), _player.isSneaking(),
                _player.isSprinting() || _player.isSwimming() || _player.isClimbing(), isInAir(_player),
                m_traces.isFresh(id, Trace.MEAL), hasLamp(_player.getInventory()), camouflageOf(_player.getInventory()));
        return new Stealth(m_rules.score(posture), m_traces.isFresh(id, Trace.SHOT), !posture.camouflage().isEmpty(),
                posture.hasLamp());
    }

    private static boolean isInAir(Player _player)
    {
        return !_player.isOnGround() && !_player.isFlying() && !_player.isClimbing();
    }

    private static boolean hasLamp(PlayerInventory _inventory)
    {
        return _inventory.getItemInMainHand().getType() == LAMP_ON || _inventory.getItemInOffHand().getType() == LAMP_ON;
    }

    private Set<EquipmentSlot> camouflageOf(PlayerInventory _inventory)
    {
        Season season = m_season.get();
        return m_camouflage.values().keySet().stream()
                .filter(slot -> m_items.identify(_inventory.getItem(slot))
                        .filter(item -> m_camouflage.hides(item, season)).isPresent())
                .collect(Collectors.toSet());
    }
}
