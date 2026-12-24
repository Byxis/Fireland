package fr.byxis.fireland.economy.unlock;

import java.util.UUID;

/**
 * A permission bought with tokens and not given yet, such as a skin.
 *
 * @param operation  the unique name of the purchase, also written on its invoice
 * @param player     who buys it
 * @param permission what the player receives
 */
public record Unlock(String operation, UUID player, String permission)
{
}
