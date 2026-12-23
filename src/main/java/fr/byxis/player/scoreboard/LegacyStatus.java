package fr.byxis.player.scoreboard;

import fr.byxis.fireland.hub.sidebar.PlayerStatus;
import fr.byxis.fireland.hub.sidebar.SidebarContent;
import fr.byxis.player.discretion.DiscretionClass;
import fr.byxis.player.discretion.DiscretionManager;
import fr.byxis.player.items.infection.virus.InfectionManager;
import fr.byxis.player.primes.PrimeEvent;
import java.util.Optional;
import java.util.function.Supplier;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;

/**
 * Give the sidebar what is still in the old code: the infection, the stealth and the bounties.
 */
public class LegacyStatus implements PlayerStatus
{
    private final Supplier<InfectionManager> m_infections;
    private final Supplier<DiscretionManager> m_stealth;

    /**
     * Create the source. The old code starts after the modules, so it is read only when a player needs it.
     *
     * @param _infections gives the infections
     * @param _stealth    gives the stealth
     */
    public LegacyStatus(Supplier<InfectionManager> _infections, Supplier<DiscretionManager> _stealth)
    {
        this.m_infections = _infections;
        this.m_stealth = _stealth;
    }

    @Override
    public Optional<String> infectionOf(Player _player)
    {
        InfectionManager infections = m_infections.get();
        return infections.isInfected(_player) ? Optional.of(infections.getInfectionName(_player)) : Optional.empty();
    }

    @Override
    public SidebarContent.Stealth stealthOf(Player _player)
    {
        DiscretionClass stealth = m_stealth.get().getDiscretion(_player.getUniqueId());
        return new SidebarContent.Stealth(stealth.getScore(), colorOf(stealth));
    }

    @Override
    public boolean isWanted(Player _player)
    {
        return PrimeEvent.getConfig().getConfig().contains(_player.getUniqueId().toString());
    }

    private static NamedTextColor colorOf(DiscretionClass _stealth)
    {
        if (_stealth.isShooting())
        {
            return NamedTextColor.DARK_RED;
        }
        if (_stealth.isUsingCamo())
        {
            return NamedTextColor.DARK_GREEN;
        }
        return _stealth.isUsingLights() ? NamedTextColor.YELLOW : NamedTextColor.GRAY;
    }
}
