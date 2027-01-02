package fr.byxis.fireland.hub.profile;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.bounty.Bounties;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.progression.nation.RankName;
import fr.byxis.fireland.progression.player.PlayerProgress;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Server;
import org.bukkit.entity.Player;

/**
 * Read the survivors in the modules that know them. A player whom the reader cannot see is treated as absent.
 */
public class ProfileReader implements ProfileSource
{
    private final Server m_server;
    private final PlayerDirectory m_players;
    private final ProgressionModule m_progression;
    private final Factions m_factions;
    private final Bounties m_bounties;
    private final Messages m_messages;

    /**
     * Create the reader.
     *
     * @param _server      the connected players
     * @param _players     every known player
     * @param _progression the levels and the nations
     * @param _factions    the factions
     * @param _bounties    the bounties
     * @param _messages    the texts
     */
    public ProfileReader(Server _server, PlayerDirectory _players, ProgressionModule _progression, Factions _factions,
                         Bounties _bounties, Messages _messages)
    {
        this.m_server = _server;
        this.m_players = _players;
        this.m_progression = _progression;
        this.m_factions = _factions;
        this.m_bounties = _bounties;
        this.m_messages = _messages;
    }

    @Override
    public void read(Player _reader, UUID _player, Consumer<Profile> _answer)
    {
        m_progression.readProgress(_player, progress -> _answer.accept(profile(_reader, _player, progress)),
                () -> m_messages.error(_reader, HubMessage.PROFILE_UNAVAILABLE));
    }

    @Override
    public List<Survivor> survivors(Player _reader)
    {
        Stream<UUID> connected = m_server.getOnlinePlayers().stream().filter(_reader::canSee).map(Player::getUniqueId);
        return Stream.of(connected, m_factions.membersOf(_reader.getUniqueId()).stream(), m_bounties.targets().stream())
                .flatMap(Function.identity())
                .collect(Collectors.toSet()).stream()
                .filter(player -> !player.equals(_reader.getUniqueId()))
                .map(player -> new Survivor(player, nameOf(player), seenBy(_reader, player).isPresent(),
                        m_bounties.amountOn(player), factionOf(player)))
                .sorted(Survivor.LIST_ORDER)
                .toList();
    }

    private Profile profile(Player _reader, UUID _player, PlayerProgress _progress)
    {
        Optional<Player> connected = seenBy(_reader, _player);
        long firstPlayed = m_server.getOfflinePlayer(_player).getFirstPlayed();
        return new Profile(_player, nameOf(_player), connected.isPresent(), _progress.level().level(),
                _progress.allegiance().nation(), rankOf(_progress), connected.flatMap(m_progression::gradeOf),
                Optional.of(firstPlayed).filter(date -> date > 0).map(Instant::ofEpochMilli), factionOf(_player),
                m_bounties.amountOn(_player), m_bounties.endOn(_player));
    }

    private RankName rankOf(PlayerProgress _progress)
    {
        return m_progression.nations().rankNameOf(_progress.allegiance());
    }

    private Optional<Player> seenBy(Player _reader, UUID _player)
    {
        return Optional.ofNullable(m_server.getPlayer(_player)).filter(_reader::canSee);
    }

    private String nameOf(UUID _player)
    {
        return m_players.find(_player).map(KnownPlayer::name).orElseGet(_player::toString);
    }

    private Optional<String> factionOf(UUID _player)
    {
        return m_factions.factionOf(_player).map(Faction::name);
    }
}
