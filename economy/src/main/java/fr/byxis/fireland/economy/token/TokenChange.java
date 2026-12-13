package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.economy.Reason;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * Tokens to add to a player, or to take from them.
 *
 * @param player    the player
 * @param amount    the tokens, negative to take them
 * @param reason    why they move
 * @param detail    what they are for, such as the name of a skin
 * @param author    the member of the staff who asked for it, or null
 * @param operation a unique name, which prevents the same change from being written on two invoices, or null
 */
public record TokenChange(UUID player, int amount, Reason reason, String detail, @Nullable UUID author,
        @Nullable String operation)
{
}
