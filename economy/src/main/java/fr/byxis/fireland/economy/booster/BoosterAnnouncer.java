package fr.byxis.fireland.economy.booster;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.economy.EconomyMessage;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Tell everyone when a booster starts and when it ends.
 */
public class BoosterAnnouncer implements Listener
{
    private static final String SOUND = "minecraft:gun.hub.selection";

    private final PlayerDirectory m_players;
    private final Messages m_messages;

    /**
     * Create the announcer.
     *
     * @param _players  gives the name of the buyers
     * @param _messages the texts
     */
    public BoosterAnnouncer(PlayerDirectory _players, Messages _messages)
    {
        this.m_players = _players;
        this.m_messages = _messages;
    }

    /**
     * Announce a booster that starts.
     *
     * @param _event the start
     */
    @EventHandler
    public void onStart(BoosterStartedEvent _event)
    {
        Booster booster = _event.getBooster();
        m_messages.info(Audience.audience(Bukkit.getOnlinePlayers()), EconomyMessage.BOOSTER_STARTED,
                Placeholder.unparsed("player", name(booster)),
                number("level", booster.level().number()),
                number("hours", booster.hours()));
        Bukkit.getOnlinePlayers().forEach(player ->
                player.playSound(player.getLocation(), SOUND, SoundCategory.AMBIENT, 1, 1));
    }

    /**
     * Announce a booster that ends.
     *
     * @param _event the end
     */
    @EventHandler
    public void onEnd(BoosterEndedEvent _event)
    {
        m_messages.info(Audience.audience(Bukkit.getOnlinePlayers()), EconomyMessage.BOOSTER_ENDED,
                Placeholder.unparsed("player", name(_event.getBooster())));
    }

    private String name(Booster _booster)
    {
        return m_players.find(_booster.buyer()).map(KnownPlayer::name).orElse("?");
    }
}
