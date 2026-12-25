package fr.byxis.fireland.hub.building;

import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;

/**
 * Knows which commands a builder can type. The others belong to the game, and could move an item or some money out of the mode.
 */
public class AllowedCommands
{
    private final BuildSettings m_settings;
    private final Function<String, Optional<String>> m_owners;

    /**
     * Create the rule.
     *
     * @param _settings the plugins and the commands that are allowed
     * @param _owners   gives the name of the plugin of a command, from what follows the slash
     */
    public AllowedCommands(BuildSettings _settings, Function<String, Optional<String>> _owners)
    {
        this.m_settings = _settings;
        this.m_owners = _owners;
    }

    /**
     * Tell if a builder can type a line.
     *
     * @param _line the line, with its slash
     * @return whether its command is allowed
     */
    public boolean isAllowed(String _line)
    {
        String label = _line.substring(1).split(" ", 2)[0].toLowerCase(Locale.ROOT);
        return m_settings.commands().contains(label.substring(label.indexOf(':') + 1))
                || m_owners.apply(label).map(name -> name.toLowerCase(Locale.ROOT))
                        .filter(m_settings.plugins()::contains).isPresent();
    }
}
