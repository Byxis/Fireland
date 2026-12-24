package fr.byxis.fireland.nest.file;

import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestKey;
import fr.byxis.fireland.nest.definition.NestName;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.definition.Opening;
import fr.byxis.fireland.nest.definition.Signals;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.definition.WaveAction;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.FinePosition;
import io.papermc.paper.math.Position;
import java.time.DayOfWeek;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Turns the content of a file into a nest, and lists everything that is missing or wrong.
 */
public final class NestReader
{
    private static final String POSITION_FORMAT = "a position such as 12 -6 40.5";
    private static final String BLOCK_FORMAT = "the position of a block such as 12 -6 40";
    private static final String DURATION_FORMAT = "a duration such as 30s, 15m, 1h or 7d";
    private static final String PAUSE = "wait ";

    private final Predicate<String> m_isItem;
    private final Predicate<String> m_isMonster;

    /**
     * Create the reader.
     *
     * @param _isItem    tells if an identifier is in the catalog of items
     * @param _isMonster tells if MythicMobs knows a monster
     */
    public NestReader(Predicate<String> _isItem, Predicate<String> _isMonster)
    {
        this.m_isItem = _isItem;
        this.m_isMonster = _isMonster;
    }

    /**
     * Read a nest.
     *
     * @param _id   its identifier
     * @param _file the content of its file
     * @return the nest or its mistakes
     */
    public NestReading read(String _id, ConfigurationSection _file)
    {
        CheckedSection file = CheckedSection.of(_file).allowOnly("name", "icon", "rating", "open", "opening",
                "conditions", "rewards", "key", "places", "signals", "waves");
        List<String> warnings = new ArrayList<>();
        CheckedSection places = file.section("places").allowOnly("hall", "entrance");
        Nest nest = new Nest(_id, readName(file.section("name")), readIcon(file),
                file.number("rating", 1, Nest.HIGHEST_RATING), file.flag("open"), readOpening(file),
                file.sections("conditions").stream().flatMap(condition -> readCondition(condition).stream()).toList(),
                readReward(file.section("rewards")), readKey(file, warnings), readPosition(places, "hall"),
                readEntrance(places.section("entrance")), readSignals(file.section("signals"), warnings),
                readWaves(file));
        List<String> mistakes = file.mistakes();
        return new NestReading(_id, mistakes.isEmpty() ? Optional.of(nest) : Optional.empty(), mistakes, warnings);
    }

    private static NestName readName(CheckedSection _name)
    {
        _name.allowOnly("fr", "en");
        return new NestName(_name.text("fr"), _name.text("en"));
    }

    private static Material readIcon(CheckedSection _file)
    {
        return _file.parsed("icon", NestReader::item, "an item of Minecraft, in capital letters", Material.STONE);
    }

    private static Optional<Material> item(String _name)
    {
        return Optional.ofNullable(Material.getMaterial(_name)).filter(Material::isItem);
    }

    private static Opening readOpening(CheckedSection _file)
    {
        if (!_file.has("opening"))
        {
            return new Opening(Set.of(), null);
        }
        CheckedSection opening = _file.section("opening").allowOnly("days", "wait");
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String name : opening.texts("days"))
        {
            findConstant(DayOfWeek.values(), name).ifPresentOrElse(days::add,
                    () -> opening.mistake("days", "has an unknown day, " + name));
        }
        Duration cooldown = opening.has("wait")
                ? opening.parsed("wait", NestText::duration, DURATION_FORMAT, Duration.ZERO) : null;
        return new Opening(days, cooldown);
    }

    private static <E extends Enum<E>> Optional<E> findConstant(E[] _values, String _name)
    {
        return Arrays.stream(_values).filter(value -> value.name().equalsIgnoreCase(_name)).findFirst();
    }

    private Optional<EntryCondition> readCondition(CheckedSection _condition)
    {
        EntryCondition.Audience who = _condition.parsed("who",
                text -> findConstant(EntryCondition.Audience.values(), text), "leader or all",
                EntryCondition.Audience.ALL);
        return switch (_condition.text("type"))
        {
            case "level" ->
            {
                _condition.allowOnly("type", "who", "minimum");
                yield Optional.of(new EntryCondition.Level(_condition.number("minimum", 1, Integer.MAX_VALUE), who));
            }
            case "item" ->
            {
                _condition.allowOnly("type", "who", "item");
                String item = _condition.text("item");
                if (!m_isItem.test(item) && item(item).isEmpty())
                {
                    _condition.mistake("item", "is neither in the catalog nor in Minecraft, " + item);
                }
                yield Optional.of(new EntryCondition.Item(item, who));
            }
            default ->
            {
                _condition.mistake("type", "must be level or item");
                yield Optional.empty();
            }
        };
    }

    private NestReward readReward(CheckedSection _reward)
    {
        _reward.allowOnly("tokens", "experience", "item", "pet");
        return new NestReward(_reward.optionalNumber("tokens"), _reward.optionalNumber("experience"),
                _reward.has("item") ? readCatalogItem(_reward) : null, _reward.optionalText("pet").orElse(null));
    }

    private String readCatalogItem(CheckedSection _section)
    {
        String item = _section.text("item");
        if (!item.isBlank() && !m_isItem.test(item))
        {
            _section.mistake("item", "is not in the catalog, " + item);
        }
        return item;
    }

    private NestKey readKey(CheckedSection _file, List<String> _warnings)
    {
        if (!_file.has("key"))
        {
            _warnings.add("key is missing, so the nest has no side room");
            return null;
        }
        CheckedSection key = _file.section("key").allowOnly("item", "door");
        return new NestKey(readCatalogItem(key), readBlock(key, "door"));
    }

    private static Entrance readEntrance(CheckedSection _entrance)
    {
        _entrance.allowOnly("world", "at");
        return new Entrance(_entrance.text("world"), readPosition(_entrance, "at"));
    }

    private static Signals readSignals(CheckedSection _signals, List<String> _warnings)
    {
        _signals.allowOnly("reset", "start", "solo", "difficulty");
        BlockPosition solo = null;
        if (_signals.has("solo"))
        {
            solo = readBlock(_signals, "solo");
        }
        else
        {
            _warnings.add("signals.solo is missing, so the map does not know the size of the group");
        }
        return new Signals(readBlock(_signals, "reset"), readBlock(_signals, "start"), solo,
                readDifficulties(_signals, _warnings));
    }

    private static List<BlockPosition> readDifficulties(CheckedSection _signals, List<String> _warnings)
    {
        if (!_signals.has("difficulty"))
        {
            _warnings.add("signals.difficulty is missing, so the map does not know the difficulty");
            return List.of();
        }
        List<BlockPosition> positions = _signals.texts("difficulty").stream()
                .flatMap(text -> NestText.block(text).stream()).toList();
        if (positions.size() != Signals.DIFFICULTIES)
        {
            _signals.mistake("difficulty", "must be a list of " + Signals.DIFFICULTIES + " positions of blocks");
        }
        return positions;
    }

    private Map<String, Wave> readWaves(CheckedSection _file)
    {
        CheckedSection section = _file.section("waves");
        Map<String, Wave> waves = new HashMap<>();
        for (String name : section.keys())
        {
            waves.put(name, readWave(section.section(name)));
        }
        if (waves.isEmpty())
        {
            _file.mistake("waves", "has no wave");
        }
        return waves;
    }

    private Wave readWave(CheckedSection _wave)
    {
        _wave.allowOnly("monster", "amount", "follows-group-size", "at", "first-delay", "delay", "delay-factor",
                "actions");
        String monster = _wave.text("monster");
        if (!monster.isBlank() && !m_isMonster.test(monster))
        {
            _wave.mistake("monster", "is unknown to MythicMobs, " + monster);
        }
        return new Wave(monster, _wave.number("amount", 1, Integer.MAX_VALUE), _wave.flag("follows-group-size"),
                readPosition(_wave, "at"), _wave.decimal("first-delay", 0), _wave.decimal("delay", 0),
                _wave.decimal("delay-factor", 1),
                _wave.texts("actions").stream().map(line -> readAction(_wave, line)).toList());
    }

    private static WaveAction readAction(CheckedSection _wave, String _line)
    {
        if (!_line.startsWith(PAUSE))
        {
            return new WaveAction.Command(_line);
        }
        Optional<Duration> length = NestText.duration(_line.substring(PAUSE.length()));
        if (length.isEmpty())
        {
            _wave.mistake("actions", "has a pause that is not " + DURATION_FORMAT + ": " + _line);
        }
        return new WaveAction.Pause(length.orElse(Duration.ZERO));
    }

    private static FinePosition readPosition(CheckedSection _section, String _key)
    {
        return _section.parsed(_key, NestText::position, POSITION_FORMAT, Position.FINE_ZERO);
    }

    private static BlockPosition readBlock(CheckedSection _section, String _key)
    {
        return _section.parsed(_key, NestText::block, BLOCK_FORMAT, Position.BLOCK_ZERO);
    }
}
