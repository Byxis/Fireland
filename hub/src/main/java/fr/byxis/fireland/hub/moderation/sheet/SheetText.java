package fr.byxis.fireland.hub.moderation.sheet;

import static fr.byxis.fireland.common.message.Placeholders.money;
import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.menu.PlayerHead;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Writes the icons of the menus about the players.
 */
public class SheetText
{
    private static final String PLAYER = "player";
    private static final String UNKNOWN = "?";

    private final Messages m_messages;

    /**
     * Create the writer.
     *
     * @param _messages the texts
     */
    public SheetText(Messages _messages)
    {
        this.m_messages = _messages;
    }

    /**
     * Get the texts.
     *
     * @return the texts
     */
    Messages messages()
    {
        return m_messages;
    }

    /**
     * Write a text for a moderator.
     *
     * @param _reader the moderator
     * @param _key    the text
     * @param _values its values
     * @return the text
     */
    Component text(Player _reader, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_reader, _key, _values);
    }

    /**
     * Insert the name of a player.
     *
     * @param _player the player
     * @return the placeholder {@code player}
     */
    static TagResolver name(KnownPlayer _player)
    {
        return Placeholder.unparsed(PLAYER, _player.name());
    }

    /**
     * Draw a player in the list.
     *
     * @param _reader the moderator
     * @param _player the player
     * @param _state  their state
     * @return the head, with the main lines
     */
    ItemStack head(Player _reader, KnownPlayer _player, PlayerState _state)
    {
        List<Component> lines = new ArrayList<>();
        lines.add(_state.faction()
                .map(faction -> text(_reader, SheetMessage.LIST_FACTION, FactionTexts.faction(faction)))
                .orElseGet(() -> text(_reader, SheetMessage.LIST_NO_FACTION)));
        lines.add(health(_reader, _state.body().health()));
        lines.addAll(combatLines(_reader, _state.fight()));
        lines.add(text(_reader, SheetMessage.LIST_AREA,
                Placeholder.component("area", text(_reader, _state.area()))));
        lines.add(text(_reader, SheetMessage.LIST_CLICKS));
        return PlayerHead.of(_player.uuid(), text(_reader, SheetMessage.LIST_PLAYER, name(_player)),
                lines.toArray(Component[]::new));
    }

    /**
     * Draw the body of a player.
     *
     * @param _reader the moderator
     * @param _body   the body
     * @return the icon
     */
    ItemStack body(Player _reader, PlayerState.Body _body)
    {
        List<Component> lines = new ArrayList<>(List.of(health(_reader, _body.health()),
                text(_reader, SheetMessage.FOOD, number("food", _body.food())),
                text(_reader, SheetMessage.THIRST, number("thirst", Math.round(_body.thirst()))),
                text(_reader, SheetMessage.STEALTH, number("stealth", Math.round(_body.stealth())))));
        _body.infection().ifPresent(kind -> lines.add(text(_reader, SheetMessage.INFECTION,
                Placeholder.component("infection", text(_reader, kind)))));
        if (_body.isLegBroken())
        {
            lines.add(text(_reader, SheetMessage.LEG));
        }
        return icon(Material.GOLDEN_APPLE, _reader, SheetMessage.STATE, lines);
    }

    /**
     * Draw the combat of a player.
     *
     * @param _reader the moderator
     * @param _fight  the combat
     * @return the icon
     */
    ItemStack fight(Player _reader, PlayerState.Fight _fight)
    {
        return icon(_fight.isFighting() ? Material.IRON_SWORD : Material.WOODEN_SWORD, _reader, SheetMessage.COMBAT,
                combatLines(_reader, _fight));
    }

    /**
     * Draw what a player has.
     *
     * @param _reader  the moderator
     * @param _fortune the money and the level
     * @return the icon
     */
    ItemStack fortune(Player _reader, PlayerState.Fortune _fortune)
    {
        return icon(Material.GOLD_INGOT, _reader, SheetMessage.MONEY, List.of(
                text(_reader, SheetMessage.MONEY_POCKET, money("money", _fortune.money())),
                text(_reader, SheetMessage.MONEY_TOKENS,
                        Placeholder.unparsed("tokens", _fortune.tokens().map(String::valueOf).orElse(UNKNOWN))),
                text(_reader, SheetMessage.MONEY_LEVEL, number("level", _fortune.level())),
                text(_reader, SheetMessage.MONEY_BOUNTY, number("money", _fortune.bounty()))));
    }

    /**
     * Draw what is known about a player who is away.
     *
     * @param _reader the moderator
     * @param _player what their file says
     * @return the icon
     */
    ItemStack away(Player _reader, AwayPlayer _player)
    {
        List<Component> lines = new ArrayList<>(List.of(
                text(_reader, SheetMessage.AWAY_DATE, FactionTexts.moment(_player.departure())),
                text(_reader, SheetMessage.AWAY_PLACE, Placeholder.unparsed("world", _player.place().world()),
                        number("x", Math.round(_player.place().x())), number("y", Math.round(_player.place().y())),
                        number("z", Math.round(_player.place().z()))),
                health(_reader, _player.health())));
        List<ItemStack> held = _player.isBuilding() ? List.of() : _player.held();
        held.forEach(item -> lines.add(text(_reader, SheetMessage.AWAY_HELD, number("amount", item.getAmount()),
                Placeholder.component("item", item.effectiveName()))));
        return icon(Material.CLOCK, _reader, SheetMessage.STATE, lines);
    }

    /**
     * Draw a button.
     *
     * @param _material the item
     * @param _reader   the moderator
     * @param _name     the name
     * @param _lines    the lines
     * @return the icon
     */
    ItemStack icon(Material _material, Player _reader, SheetMessage _name, SheetMessage... _lines)
    {
        return icon(_material, _reader, _name, Stream.of(_lines).map(line -> text(_reader, line)).toList());
    }

    private ItemStack icon(Material _material, Player _reader, SheetMessage _name, List<Component> _lines)
    {
        return MenuIcon.of(_material, text(_reader, _name), _lines.toArray(Component[]::new));
    }

    private Component health(Player _reader, double _health)
    {
        return text(_reader, SheetMessage.HEALTH, number("health", (long) Math.ceil(_health)));
    }

    private List<Component> combatLines(Player _reader, PlayerState.Fight _fight)
    {
        if (!_fight.isFighting())
        {
            return List.of(text(_reader, SheetMessage.COMBAT_NONE));
        }
        List<Component> lines = new ArrayList<>();
        lines.add(text(_reader, SheetMessage.COMBAT_TIME,
                number("seconds", _fight.secondsLeft())));
        _fight.attacker().ifPresent(attacker -> lines.add(text(_reader, SheetMessage.COMBAT_ATTACKER,
                Placeholder.unparsed(PLAYER, attacker))));
        return lines;
    }
}
