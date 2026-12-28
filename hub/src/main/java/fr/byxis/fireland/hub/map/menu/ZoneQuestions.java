package fr.byxis.fireland.hub.map.menu;

import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import java.util.function.Consumer;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The windows that ask a builder something about a zone.
 */
interface ZoneQuestions
{
    /**
     * Ask the name of a new zone.
     *
     * @param _player  the builder
     * @param _typed   what they typed before, or an empty text
     * @param _problem why this name was refused, or null the first time
     * @param _answer  receives the text
     */
    void askName(Player _player, String _typed, @Nullable HubMessage _problem, Consumer<String> _answer);

    /**
     * Ask why a zone goes back to the builders.
     *
     * @param _player the reviewer
     * @param _zone   the name of the zone
     * @param _answer receives the reason
     * @param _cancel runs if the player cancels, to show what they came from
     */
    void askReason(Player _player, String _zone, Consumer<String> _answer, Runnable _cancel);

    /**
     * Ask to confirm what cannot be undone.
     *
     * @param _player   who asked for it
     * @param _zone     the name of the zone
     * @param _question the question
     * @param _warning  what is lost
     * @param _action   what to do if they accept
     * @param _cancel   runs if the player cancels, to show what they came from
     */
    void confirm(Player _player, String _zone, MapZoneMessage _question, MapZoneMessage _warning, Runnable _action,
                 Runnable _cancel);
}
