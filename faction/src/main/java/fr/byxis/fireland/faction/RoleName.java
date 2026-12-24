package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * The name of a role.
 *
 * @param role the role
 */
public record RoleName(Role role) implements MessageKey
{
    @Override
    public String path()
    {
        return "faction.role." + role.name().toLowerCase(Locale.ROOT);
    }
}
