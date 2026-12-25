package fr.byxis.fireland.hub.welcome;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;

/**
 * Draw the windows of the first connection.
 */
public class WelcomeDialogs
{
    private static final String KEY_START = "welcome/";
    private static final String NAMESPACE = "fireland";
    private static final int TEXT_WIDTH = 400;

    private final Messages m_messages;
    private final Rules m_rules;
    private final int m_minimumAge;

    /**
     * Create the windows.
     *
     * @param _messages   the texts
     * @param _rules      the rules of the server
     * @param _minimumAge the age to play on the server
     */
    public WelcomeDialogs(Messages _messages, Rules _rules, int _minimumAge)
    {
        this.m_messages = _messages;
        this.m_rules = _rules;
        this.m_minimumAge = _minimumAge;
    }

    /**
     * Draw a window that only its buttons can close. It closes at the click instead of waiting for the next window, because
     * the game shows the reason of a disconnection only when no window is open.
     *
     * @param _window   the window
     * @param _language the language of the reader
     * @return the window
     */
    public Dialog create(WelcomeWindow _window, Language _language)
    {
        List<ActionButton> buttons = _window.answers().stream().map(answer -> button(answer, _language)).toList();
        DialogBase base = switch (_window)
        {
            case LANGUAGE -> base(inEveryLanguage(HubMessage.WELCOME_LANGUAGE_TITLE, " / ", _language),
                    inEveryLanguage(HubMessage.WELCOME_LANGUAGE, "\n\n", _language));
            case RULES -> base(text(_language, HubMessage.WELCOME_RULES_TITLE), m_rules.text(_language));
            case AGE -> base(text(_language, HubMessage.WELCOME_AGE_TITLE), text(_language, HubMessage.WELCOME_AGE));
            case AGE_WARNING -> base(text(_language, HubMessage.WELCOME_AGE_TITLE),
                    text(_language, HubMessage.WELCOME_AGE_WARNING));
        };
        return Dialog.create(factory -> factory.empty().base(base)
                .type(DialogType.confirmation(buttons.getFirst(), buttons.getLast())));
    }

    /**
     * Draw the rules for a player who is in the game.
     *
     * @param _language the language of the reader
     * @return a window that the player can close
     */
    public Dialog createRules(Language _language)
    {
        DialogBase base = DialogBase.builder(text(_language, HubMessage.WELCOME_RULES_TITLE))
                .body(List.of(DialogBody.plainMessage(m_rules.text(_language), TEXT_WIDTH))).build();
        return Dialog.create(factory -> factory.empty().base(base).type(DialogType.notice()));
    }

    /**
     * Find the button that sent a click.
     *
     * @param _key the key of the click
     * @return the answer, or nothing if the click comes from another window
     */
    public static Optional<WelcomeAnswer> findAnswer(Key _key)
    {
        return Stream.of(WelcomeAnswer.values()).filter(answer -> keyOf(answer).equals(_key)).findFirst();
    }

    /**
     * Get a text of the first connection.
     *
     * @param _language the language of the reader
     * @param _key      the text
     * @return the text, with the minimum age where it is needed
     */
    public Component text(Language _language, MessageKey _key)
    {
        return m_messages.text(_language, _key, Formatter.number("age", m_minimumAge));
    }

    private static Key keyOf(WelcomeAnswer _answer)
    {
        return Key.key(NAMESPACE, KEY_START + _answer.id());
    }

    private static DialogBase base(Component _title, Component _text)
    {
        return DialogBase.builder(_title)
                .canCloseWithEscape(false)
                .body(List.of(DialogBody.plainMessage(_text, TEXT_WIDTH)))
                .build();
    }

    private ActionButton button(WelcomeAnswer _answer, Language _language)
    {
        return ActionButton.builder(text(_language, _answer))
                .action(DialogAction.customClick(keyOf(_answer), null)).build();
    }

    private Component inEveryLanguage(MessageKey _key, String _separator, Language _first)
    {
        return Component.join(JoinConfiguration.separator(Component.text(_separator)),
                Stream.concat(Stream.of(_first), Stream.of(Language.values()).filter(language -> language != _first))
                        .map(language -> text(language, _key)).toList());
    }
}
