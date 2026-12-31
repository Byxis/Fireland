package fr.byxis.fireland.nest.file;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Copies one nest of the {@code essaim.yml} of version 5 over the file that the plugin ships. The name, the icon and the
 * rating were not in the old file, so they stay as shipped, and so does the level when the old file asks for none.
 */
final class LegacyNest
{
    /** Their rooms are not finished, but the old file says that they are open. */
    private static final Set<String> UNDER_CONSTRUCTION = Set.of("abysses", "territoire-du-yokai");
    private static final Map<String, String> TROPHIES = Map.of(
            "boutlangue", "tongue_piece",
            "coeurmycelien", "mycelian_heart",
            "excroissance", "growth",
            "morceaukeratine", "keratin_piece",
            "oeilarrache", "torn_eye",
            "secretiontoxique", "toxic_secretion",
            "oeilabysses", "abyss_eye");
    private static final Pattern TROPHY = Pattern.compile("wm give Player (\\S+)");
    private static final Pattern PET = Pattern.compile("luckperms user Player permission set (\\S+) true");

    private final String m_id;
    private final ConfigurationSection m_old;
    private final YamlConfiguration m_file;
    private final List<String> m_doubts = new ArrayList<>();

    private LegacyNest(String _id, ConfigurationSection _old, YamlConfiguration _file)
    {
        this.m_id = _id;
        this.m_old = _old;
        this.m_file = _file;
    }

    /**
     * Copy a nest.
     *
     * @param _id   its identifier
     * @param _old  its part of the old file
     * @param _file the shipped file, which receives the values
     * @return what could not be copied and must be checked by hand
     */
    static List<String> copy(String _id, ConfigurationSection _old, YamlConfiguration _file)
    {
        LegacyNest nest = new LegacyNest(_id, _old, _file);
        nest.copyAll();
        return nest.m_doubts;
    }

    private void copyAll()
    {
        m_file.set("open", !m_old.getBoolean("closed") && !UNDER_CONSTRUCTION.contains(m_id));
        copyConditions();
        copyRewards();
        copyDoor();
        copyPosition("hub", "places.hall");
        m_file.set("places.entrance.world", m_old.getString("entry.position.world"));
        copyPosition("entry", "places.entrance.at");
        copyPosition("reset", "signals.reset");
        copyPosition("start", "signals.start");
        copyPosition("solo", "signals.solo");
        copyDifficulties();
        copyWaves();
    }

    private void copyConditions()
    {
        List<Map<?, ?>> conditions = new ArrayList<>();
        for (Map<?, ?> old : m_old.getMapList("conditions"))
        {
            Map<String, Object> condition = new LinkedHashMap<>();
            if ("level".equals(old.get("type")))
            {
                condition.put("type", "level");
                condition.put("minimum", old.get("level"));
            }
            else
            {
                condition.put("type", "item");
                condition.put("item", old.get("material"));
                doubt("the condition asks for any " + old.get("material") + ", without the name " + old.get("display-name"));
            }
            condition.put("who", old.get("scope"));
            conditions.add(condition);
        }
        if (conditions.isEmpty() && UNDER_CONSTRUCTION.contains(m_id))
        {
            return;
        }
        if (conditions.stream().noneMatch(LegacyNest::isLevel))
        {
            conditions.addAll(0, m_file.getMapList("conditions").stream().filter(LegacyNest::isLevel).toList());
        }
        m_file.set("conditions", conditions.isEmpty() ? null : conditions);
    }

    private static boolean isLevel(Map<?, ?> _condition)
    {
        return "level".equals(_condition.get("type"));
    }

    private void copyRewards()
    {
        ConfigurationSection rewards = m_file.createSection("rewards");
        rewards.set("tokens", m_old.isInt("rewards.jetons") ? m_old.getInt("rewards.jetons")
                : m_old.getInt("rewards.jetons.amount"));
        rewards.set("experience", m_old.getInt("rewards.xp"));
        for (Object reward : m_old.getList("rewards.commands", List.of()))
        {
            copyCommand(rewards, String.valueOf(reward instanceof Map<?, ?> values ? values.get("command") : reward));
        }
    }

    private void copyCommand(ConfigurationSection _rewards, String _command)
    {
        Matcher trophy = TROPHY.matcher(_command);
        Matcher pet = PET.matcher(_command);
        if (trophy.matches() && TROPHIES.containsKey(trophy.group(1)))
        {
            _rewards.set("item", TROPHIES.get(trophy.group(1)));
        }
        else if (pet.matches())
        {
            _rewards.set("pet", pet.group(1));
        }
        else
        {
            doubt("the reward is not copied: " + _command);
        }
    }

    /**
     * Copy the position of the door. A nest without side room had a door near the center of the world.
     */
    private void copyDoor()
    {
        boolean isNowhere = m_old.getInt("key.position.x") == 0 && m_old.getInt("key.position.z") == 0;
        if (isNowhere)
        {
            m_file.set("key", null);
        }
        else
        {
            copyPosition("key", "key.door");
        }
    }

    private void copyDifficulties()
    {
        if (!m_old.contains("difficulty"))
        {
            m_file.set("signals.difficulty", null);
            doubt("the map does not receive the difficulty");
            return;
        }
        List<String> positions = new ArrayList<>();
        for (String difficulty : List.of("1", "2", "3"))
        {
            position("difficulty." + difficulty + ".position").ifPresent(positions::add);
        }
        m_file.set("signals.difficulty", positions);
    }

    private void copyWaves()
    {
        ConfigurationSection waves = m_file.createSection("waves");
        ConfigurationSection old = m_old.getConfigurationSection("spawners");
        for (String name : old == null ? Set.<String>of() : old.getKeys(false))
        {
            copyWave(name, waves.createSection(name));
        }
    }

    private void copyWave(String _name, ConfigurationSection _wave)
    {
        String path = "spawners." + _name + ".";
        _wave.set("monster", m_old.getString(path + "type"));
        _wave.set("amount", m_old.getInt(path + "amount"));
        _wave.set("follows-group-size", m_old.getBoolean(path + "affected-by-difficulty"));
        _wave.set("at", position(path + "position").orElse(null));
        _wave.set("first-delay", m_old.get(path + "activation-delay"));
        _wave.set("delay", m_old.get(path + "spawn-delay"));
        String command = m_old.getString(path + "command", "").trim().replaceAll("\\s+", " ");
        if (!command.isEmpty())
        {
            _wave.set("actions", List.of(command));
        }
    }

    /**
     * Copy a position, or keep the shipped one if the old one is wrong.
     *
     * @param _old its name in the old file
     * @param _new its path in the new file
     */
    private void copyPosition(String _old, String _new)
    {
        position(_old + ".position").ifPresent(position -> m_file.set(_new, position));
    }

    private Optional<String> position(String _path)
    {
        List<String> axes = List.of("x", "y", "z");
        for (String axis : axes)
        {
            String path = _path + "." + axis;
            if (!m_old.isInt(path) && !m_old.isDouble(path))
            {
                doubt(path + " is not a number, so the position is not copied: " + m_old.get(path));
                return Optional.empty();
            }
        }
        return Optional.of(NestText.format(
                axes.stream().mapToDouble(axis -> m_old.getDouble(_path + "." + axis)).toArray()));
    }

    private void doubt(String _text)
    {
        m_doubts.add(m_id + ": " + _text);
    }
}
