package fr.byxis.fireland.hub.staff;

import fr.byxis.fireland.hub.HubPermission;
import java.util.Collection;
import org.bukkit.entity.Player;

/**
 * Speed up the staff who glide with an empty hand, and more when they sneak. Run it on the main thread at every tick.
 */
public class ElytraBoost
{
    private static final double BOOST = 0.01;
    private static final double SNEAKING_BOOST = 0.1;

    /**
     * Run once for every connected player.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            if (player.isGliding() && player.getInventory().getItemInMainHand().isEmpty()
                    && player.hasPermission(HubPermission.STAFF_BOOST.path()))
            {
                double boost = player.isSneaking() ? SNEAKING_BOOST : BOOST;
                player.setVelocity(player.getVelocity().add(player.getLocation().getDirection().multiply(boost)));
            }
        }
    }
}
