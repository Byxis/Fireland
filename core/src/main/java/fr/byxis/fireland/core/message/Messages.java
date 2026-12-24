package fr.byxis.fireland.core.message;

import java.util.Arrays;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Send texts to players in their own language, with the same prefix and colors everywhere.
 *
 * <p>The texts use MiniMessage, the text format of Paper: tags such as {@code <gold>} or {@code <click>} replace the old
 * section sign codes. A variable is written {@code <name>} in the file and given as a placeholder. A placeholder made
 * with {@code Placeholder.unparsed} is shown as it is, so a player cannot add a color or a link through it.</p>
 */
public class Messages
{
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final Translations m_translations;
    private final Languages m_languages;

    /**
     * Create the sender.
     *
     * @param _translations the texts of every language
     * @param _languages    the language of each reader
     */
    public Messages(Translations _translations, Languages _languages)
    {
        this.m_translations = _translations;
        this.m_languages = _languages;
    }

    /**
     * Send a neutral message.
     *
     * @param _audience     who receives it, each in their own language
     * @param _key          the text
     * @param _placeholders the variables of the text
     */
    public void info(Audience _audience, MessageKey _key, TagResolver... _placeholders)
    {
        send(_audience, NamedTextColor.GRAY, _key, _placeholders);
    }

    /**
     * Send a message that confirms an action.
     *
     * @param _audience     who receives it, each in their own language
     * @param _key          the text
     * @param _placeholders the variables of the text
     */
    public void success(Audience _audience, MessageKey _key, TagResolver... _placeholders)
    {
        send(_audience, NamedTextColor.GREEN, _key, _placeholders);
    }

    /**
     * Send a message that refuses an action.
     *
     * @param _audience     who receives it, each in their own language
     * @param _key          the text
     * @param _placeholders the variables of the text
     */
    public void error(Audience _audience, MessageKey _key, TagResolver... _placeholders)
    {
        send(_audience, NamedTextColor.RED, _key, _placeholders);
    }

    /**
     * Get the language of a reader, for a text that is not in the message files.
     *
     * @param _audience the reader
     * @return the language they chose, or else the one of their game
     */
    public Language languageOf(Audience _audience)
    {
        return m_languages.of(_audience);
    }

    /**
     * Get a text without the prefix, for example for a menu.
     *
     * @param _audience     who reads it, which gives the language
     * @param _key          the text
     * @param _placeholders the variables of the text
     * @return the text in the language of the reader, or in French if the reader has none, like the console
     */
    public Component text(Audience _audience, MessageKey _key, TagResolver... _placeholders)
    {
        return text(languageOf(_audience), _key, _placeholders);
    }

    /**
     * Get a text without the prefix in a given language, for a player who is not in the game yet.
     *
     * @param _language     the language
     * @param _key          the text
     * @param _placeholders the variables of the text
     * @return the text
     */
    public Component text(Language _language, MessageKey _key, TagResolver... _placeholders)
    {
        return MINI_MESSAGE.deserialize(m_translations.find(_key, _language), _placeholders);
    }

    /**
     * Get a text in every language, one under the other, for a player whose language is not known yet.
     *
     * @param _key          the text
     * @param _placeholders the variables of the text
     * @return the text in French, then in English
     */
    public Component textInEveryLanguage(MessageKey _key, TagResolver... _placeholders)
    {
        return Component.join(JoinConfiguration.separator(Component.text("\n\n")), Arrays.stream(Language.values())
                .map(language -> text(language, _key, _placeholders))
                .toList());
    }

    private void send(Audience _audience, NamedTextColor _color, MessageKey _key, TagResolver... _placeholders)
    {
        _audience.forEachAudience(reader -> reader.sendMessage(Component.text()
                .append(text(reader, CoreMessage.PREFIX))
                .append(text(reader, _key, _placeholders).colorIfAbsent(_color))));
    }
}
