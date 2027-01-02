package fr.byxis.fireland.progression.grade;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.core.config.ConfigurationFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.minimessage.tag.standard.StandardTags;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.entity.EntityDamageEvent.DamageCause;
import org.bukkit.permissions.Permissible;

/**
 * What everybody reads when a player with a paid rank joins, leaves or dies. The staff writes one text for each paid
 * rank. These texts accept colors and styles, but neither links nor commands.
 */
public class GradeMessages
{
    /** The player joins. */
    public static final String JOIN = "join";
    /** The player leaves. */
    public static final String QUIT = "quit";
    /** Another player killed the player. */
    public static final String PLAYER_KILL = "player-kill";
    /** The player died from an infection. */
    public static final String INFECTION = "infection";

    private static final String NAME = "rank-messages.yml";
    private static final String PERMISSION = "fireland.message.";
    private static final List<String> MESSAGES = Stream.concat(Stream.of(JOIN, QUIT, PLAYER_KILL, INFECTION),
            Stream.of(DamageCause.values()).map(GradeMessages::nameOf)).toList();
    private static final MiniMessage FORMAT = MiniMessage.builder()
            .tags(TagResolver.resolver(StandardTags.color(), StandardTags.decorations(), StandardTags.gradient(),
                    StandardTags.reset()))
            .build();

    private final Path m_file;
    private final YamlConfiguration m_texts;

    private GradeMessages(Path _file, YamlConfiguration _texts)
    {
        this.m_file = _file;
        this.m_texts = _texts;
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the messages
     * @throws IllegalStateException if the file has an unknown message
     */
    public static GradeMessages load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.loadAsWritten(_folder, NAME, _resources);
        file.keys().forEach(grade -> file.section(grade).allowOnly(MESSAGES.toArray(String[]::new)));
        YamlConfiguration texts = ConfigurationFile.load(_folder, NAME, _resources);
        texts.setDefaults(new YamlConfiguration());
        return new GradeMessages(_folder.resolve(NAME), texts);
    }

    /**
     * Get the name of the message of a death.
     *
     * @param _cause the cause
     * @return the name
     */
    public static String nameOf(DamageCause _cause)
    {
        return _cause.name().toLowerCase(Locale.ROOT).replace('_', '-');
    }

    /**
     * Get the paid ranks, from the highest to the lowest.
     *
     * @return the names
     */
    public List<String> grades()
    {
        return List.copyOf(m_texts.getKeys(false));
    }

    /**
     * Get the messages that each paid rank can have.
     *
     * @return the names
     */
    public List<String> messages()
    {
        return MESSAGES;
    }

    /**
     * Get the rank of a player.
     *
     * @param _permissions the permissions of the player
     * @return the first rank of the file that the player has
     */
    public Optional<String> gradeOf(Permissible _permissions)
    {
        return grades().stream().filter(grade -> _permissions.hasPermission(PERMISSION + grade)).findFirst();
    }

    /**
     * Get a message of the highest paid rank of a player.
     *
     * @param _permissions the permissions of the player
     * @param _message     the name of the message
     * @param _player      the name of the player
     * @param _killer      the name of the killer, or an empty text
     * @return the message, or empty if the player has no paid rank or if the staff wrote none
     */
    public Optional<Component> find(Permissible _permissions, String _message, String _player, String _killer)
    {
        return gradeOf(_permissions)
                .map(grade -> m_texts.getString(grade + "." + _message))
                .filter(text -> !text.isBlank())
                .map(text -> FORMAT.deserialize(text, Placeholder.unparsed("player", _player),
                        Placeholder.unparsed("killer", _killer)));
    }

    /**
     * Change a message and write the file.
     *
     * @param _grade   the paid rank
     * @param _message the name of the message
     * @param _text    the new text
     * @return false if the paid rank or the message does not exist
     */
    public boolean change(String _grade, String _message, String _text)
    {
        if (!grades().contains(_grade) || !MESSAGES.contains(_message))
        {
            return false;
        }
        m_texts.set(_grade + "." + _message, _text);
        try
        {
            m_texts.save(m_file.toFile());
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not write " + m_file, e);
        }
        return true;
    }
}
