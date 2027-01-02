package fr.byxis.fireland.hub.profile;

import fr.byxis.fireland.core.menu.MenuClick;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * What the buttons of a profile lead to, in the other modules.
 *
 * @param levels   opens the rewards of the levels, with the way back
 * @param nation   opens the choice of the nation, with what to do after the answer
 * @param faction  opens the menu of the faction, with the way back
 * @param canOffer tells whether the first player can put a bounty on the connected second one
 * @param offer    opens the choice of the amount of a bounty, with the way back
 */
public record ProfileActions(BiConsumer<Player, Consumer<MenuClick>> levels, BiConsumer<Player, Runnable> nation,
                             BiConsumer<Player, Consumer<MenuClick>> faction, BiPredicate<Player, UUID> canOffer,
                             Offer offer)
{
    /**
     * Open the choice of the amount of a bounty.
     */
    @FunctionalInterface
    public interface Offer
    {
        /**
         * Open it.
         *
         * @param _player who offers
         * @param _target the other player
         * @param _back   opens the previous menu
         */
        void open(Player _player, UUID _target, Consumer<MenuClick> _back);
    }
}
