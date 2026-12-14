package fr.byxis.fireland.progression.player;

import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.Sql;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.progression.level.LevelProgress;
import fr.byxis.fireland.progression.nation.Allegiance;
import fr.byxis.fireland.progression.nation.ChoiceRight;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.quest.BlockPlace;
import fr.byxis.fireland.progression.quest.DailyQuests;
import fr.byxis.fireland.progression.quest.QuestProgress;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.jetbrains.annotations.Nullable;

/**
 * Read and write the progress of the players, each in one transaction.
 */
public class PlayerProgressRepository implements PlayerDataRepository<PlayerProgress>
{
    private static final String READ = "SELECT level, experience, nation, kills, choice_right, quest_date, bonus_taken,"
            + " victims_date FROM progression_players WHERE player = ?";
    private static final String WRITE = "REPLACE INTO progression_players (player, level, experience, nation, kills,"
            + " choice_right, quest_date, bonus_taken, victims_date) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
    private static final List<String> CLEAR = List.of(
            "DELETE FROM progression_level_rewards WHERE player = ?",
            "DELETE FROM progression_quests WHERE player = ?",
            "DELETE FROM progression_quest_blocks WHERE player = ?",
            "DELETE FROM progression_victims WHERE player = ?");

    private final Database m_database;

    /**
     * Create the repository.
     *
     * @param _database the database, with the tables of {@link fr.byxis.fireland.progression.ProgressionSchema}
     */
    public PlayerProgressRepository(Database _database)
    {
        this.m_database = _database;
    }

    @Override
    public PlayerProgress load(UUID _uuid)
    {
        String player = _uuid.toString();
        return Sql.inTransaction(m_database, "Could not read the progress of " + _uuid, connection ->
        {
            List<Row> rows = Sql.query(connection, result -> new Row(
                    new LevelProgress(result.getInt("level"), result.getInt("experience")),
                    new Allegiance(Nation.valueOf(result.getString("nation")), result.getInt("kills"),
                            ChoiceRight.valueOf(result.getString("choice_right"))),
                    result.getObject("quest_date", LocalDate.class), result.getBoolean("bonus_taken"),
                    result.getObject("victims_date", LocalDate.class)), READ, player);
            return rows.isEmpty() ? PlayerProgress.START : complete(connection, player, rows.getFirst());
        });
    }

    @Override
    public void save(UUID _uuid, PlayerProgress _data)
    {
        String player = _uuid.toString();
        Sql.inTransaction(m_database, "Could not save the progress of " + _uuid, connection ->
        {
            DailyQuests quests = _data.quests();
            Allegiance allegiance = _data.allegiance();
            Sql.update(connection, WRITE, player, _data.level().level(), _data.level().experience(),
                    allegiance.nation().name(), allegiance.kills(), allegiance.right().name(),
                    quests == null ? null : quests.date(), quests != null && quests.isBonusTaken(),
                    _data.victims().date());
            for (String clear : CLEAR)
            {
                Sql.update(connection, clear, player);
            }
            insert(connection, "progression_level_rewards (player, level)",
                    _data.rewards().stream().map(level -> List.<Object>of(player, level)).toList());
            insert(connection, "progression_victims (player, victim)",
                    _data.victims().players().stream().map(victim -> List.<Object>of(player, victim.toString())).toList());
            if (quests != null)
            {
                insertQuests(connection, player, quests.quests());
            }
            return null;
        });
    }

    private static PlayerProgress complete(Connection _connection, String _player, Row _row) throws SQLException
    {
        Set<Integer> rewards = new HashSet<>(Sql.query(_connection, result -> result.getInt("level"),
                "SELECT level FROM progression_level_rewards WHERE player = ?", _player));
        Set<UUID> victims = new HashSet<>(Sql.query(_connection, result -> UUID.fromString(result.getString("victim")),
                "SELECT victim FROM progression_victims WHERE player = ?", _player));
        DailyQuests quests = _row.questDate() == null ? null
                : new DailyQuests(_row.questDate(), readQuests(_connection, _player), _row.isBonusTaken());
        return new PlayerProgress(_row.level(), _row.allegiance(), rewards, quests,
                new Victims(_row.victimsDate(), victims));
    }

    private static List<QuestProgress> readQuests(Connection _connection, String _player) throws SQLException
    {
        Map<String, Set<BlockPlace>> blocks = Sql.query(_connection, result -> Map.entry(result.getString("quest"),
                new BlockPlace(result.getString("world"), result.getInt("x"), result.getInt("y"), result.getInt("z"))),
                "SELECT quest, world, x, y, z FROM progression_quest_blocks WHERE player = ?", _player).stream()
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())));
        return Sql.query(_connection, result -> new QuestProgress(result.getString("quest"), result.getInt("amount"),
                blocks.getOrDefault(result.getString("quest"), Set.of()), result.getBoolean("finished")),
                "SELECT quest, amount, finished FROM progression_quests WHERE player = ? ORDER BY position", _player);
    }

    private static void insertQuests(Connection _connection, String _player, List<QuestProgress> _quests)
            throws SQLException
    {
        List<List<Object>> quests = new ArrayList<>();
        List<List<Object>> blocks = new ArrayList<>();
        for (QuestProgress quest : _quests)
        {
            quests.add(List.of(_player, quests.size(), quest.quest(), quest.amount(), quest.isFinished()));
            quest.blocks().forEach(block -> blocks.add(
                    List.of(_player, quest.quest(), block.world(), block.x(), block.y(), block.z())));
        }
        insert(_connection, "progression_quests (player, position, quest, amount, finished)", quests);
        insert(_connection, "progression_quest_blocks (player, quest, world, x, y, z)", blocks);
    }

    private static void insert(Connection _connection, String _table, List<List<Object>> _rows) throws SQLException
    {
        if (!_rows.isEmpty())
        {
            String row = "(" + String.join(", ", Collections.nCopies(_rows.getFirst().size(), "?")) + ")";
            Sql.update(_connection, "INSERT INTO " + _table + " VALUES "
                    + String.join(", ", Collections.nCopies(_rows.size(), row)),
                    _rows.stream().flatMap(List::stream).toArray());
        }
    }

    private record Row(LevelProgress level, Allegiance allegiance, @Nullable LocalDate questDate, boolean isBonusTaken,
            LocalDate victimsDate)
    {
    }
}
