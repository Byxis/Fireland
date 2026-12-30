package fr.byxis.fireland.faction;

import fr.byxis.fireland.common.time.PlayerTime;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * What the texts of the factions share: the names, the dates, and a message for every member.
 */
public class FactionTexts
{
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(PlayerTime.ZONE);
    private static final DateTimeFormatter MOMENT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm").withZone(PlayerTime.ZONE);

    private final Messages m_messages;
    private final PlayerDirectory m_players;

    /**
     * Create the texts.
     *
     * @param _messages the texts
     * @param _players  every known player
     */
    public FactionTexts(Messages _messages, PlayerDirectory _players)
    {
        this.m_messages = _messages;
        this.m_players = _players;
    }

    /**
     * Get the texts.
     *
     * @return the texts
     */
    public Messages messages()
    {
        return m_messages;
    }

    /**
     * Insert the name of a faction, in its color.
     *
     * @param _faction the faction
     * @return the placeholder {@code faction}
     */
    public static TagResolver faction(Faction _faction)
    {
        return Placeholder.component("faction", Component.text(_faction.name(), _faction.color().text()));
    }

    /**
     * Insert a day, in the time zone of the players.
     *
     * @param _date the date
     * @return the placeholder {@code date}
     */
    public static TagResolver date(Instant _date)
    {
        return Placeholder.unparsed("date", DATE.format(_date));
    }

    /**
     * Insert a day with its hour, in the time zone of the players.
     *
     * @param _date the date
     * @return the placeholder {@code date}
     */
    public static TagResolver moment(Instant _date)
    {
        return Placeholder.unparsed("date", MOMENT.format(_date));
    }

    /**
     * Insert the name of a player.
     *
     * @param _player the player, connected or not
     * @return the placeholder {@code player}
     */
    public TagResolver player(UUID _player)
    {
        return Placeholder.unparsed("player", nameOf(_player));
    }

    /**
     * Get the name of a player.
     *
     * @param _player the player, connected or not
     * @return the name, or the identifier if the player is unknown
     */
    public String nameOf(UUID _player)
    {
        return m_players.find(_player).map(KnownPlayer::name).orElseGet(_player::toString);
    }

    /**
     * Send a message of a member to the private chat of the faction. The console keeps it too.
     *
     * @param _faction the faction
     * @param _author  the name of the member who writes
     * @param _message what the member wrote, shown as it is
     */
    public void chat(Faction _faction, String _author, String _message)
    {
        List<CommandSender> readers = new ArrayList<>();
        readers.add(Bukkit.getConsoleSender());
        Bukkit.getOnlinePlayers().stream()
                .filter(player -> _faction.members().containsKey(player.getUniqueId()))
                .forEach(readers::add);
        readers.forEach(reader -> reader.sendMessage(m_messages.text(reader, FactionMessage.CHAT_LINE,
                faction(_faction), Placeholder.unparsed("player", _author),
                Placeholder.unparsed("message", _message))));
    }

    /**
     * Tell something to every connected member of a faction.
     *
     * @param _faction the faction
     * @param _key     the text
     * @param _values  the values of the text
     */
    public void tellMembers(Faction _faction, MessageKey _key, TagResolver... _values)
    {
        tellMembers(_faction, _key, player -> TagResolver.resolver(_values));
    }

    /**
     * Tell something to every connected member of a faction, with values that depend on the language of each one.
     *
     * @param _faction the faction
     * @param _key     the text
     * @param _values  gives the values of the text for a member
     */
    public void tellMembers(Faction _faction, MessageKey _key, Function<Player, TagResolver> _values)
    {
        for (Player player : Bukkit.getOnlinePlayers())
        {
            if (_faction.members().containsKey(player.getUniqueId()))
            {
                m_messages.info(player, _key, _values.apply(player));
            }
        }
    }
}
