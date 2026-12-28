package fr.byxis.fireland.faction;

import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;

/**
 * Asks a player before something that cannot be undone.
 */
@FunctionalInterface
public interface Confirmation
{
    /**
     * Ask the question.
     *
     * @param _player   who is asked
     * @param _question the question
     * @param _warning  what will change
     * @param _action   runs on the main thread if the player accepts
     * @param _refusal  runs on the main thread if the player refuses, to show what they came from
     */
    void ask(Player _player, Component _question, Component _warning, Runnable _action, Runnable _refusal);
}
