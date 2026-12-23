package fr.byxis.fireland.hub.chat;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextReplacementConfig;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

/**
 * Find the players mentioned in a message. A name counts when it is a whole word. After {@code @}, its capital letters do
 * not matter. Without it they do, so an ordinary word warns fewer players. Everyone is mentioned only with
 * {@code @everyone}.
 */
public class Mentions
{
    private static final String SIGN = "@";
    private static final String EVERYONE = "everyone";
    private static final String NOTHING = "(?!)";
    private static final String NOT_BEFORE = "(?<![\\p{L}\\p{N}_@])";
    private static final String NOT_AFTER = "(?![\\p{L}\\p{N}_])";

    private final Map<String, String> m_names;
    private final Pattern m_pattern;

    /**
     * Prepare the search.
     *
     * @param _names              the names that can be mentioned
     * @param _canMentionEveryone whether {@code @everyone} is more than a word
     */
    public Mentions(Collection<String> _names, boolean _canMentionEveryone)
    {
        this.m_names = _names.stream().collect(Collectors.toMap(Mentions::simplify, Function.identity(), (a, b) -> a));
        Stream<String> words = _names.stream().map(name -> withSign(name) + "|" + Pattern.quote(name));
        Stream<String> everyone = Stream.of(_canMentionEveryone ? withSign(EVERYONE) : NOTHING);
        this.m_pattern = Pattern.compile(NOT_BEFORE
                + Stream.concat(everyone, words).collect(Collectors.joining("|", "(?:", ")")) + NOT_AFTER);
    }

    /**
     * Find the mentioned players.
     *
     * @param _text the message, without its colors
     * @return their names, each one once
     */
    public Set<String> findNames(String _text)
    {
        Set<String> names = new HashSet<>();
        m_pattern.matcher(_text).results().filter(match -> !isEveryone(match))
                .forEach(match -> names.add(nameOf(match)));
        return names;
    }

    /**
     * Tell if the message is for everyone.
     *
     * @param _text the message, without its colors
     * @return true if everyone is mentioned by someone who can do it
     */
    public boolean isForEveryone(String _text)
    {
        return m_pattern.matcher(_text).results().anyMatch(Mentions::isEveryone);
    }

    /**
     * Put each mention in color, with {@code @} and the capital letters of the player. The rest does not change.
     *
     * @param _message the message
     * @return the message to show
     */
    public Component highlight(Component _message)
    {
        return _message.replaceText(TextReplacementConfig.builder().match(m_pattern)
                .replacement((match, word) -> show(isEveryone(match) ? EVERYONE : nameOf(match))).build());
    }

    private static Component show(String _name)
    {
        return Component.text().append(Component.text(SIGN, NamedTextColor.GOLD))
                .append(Component.text(_name, NamedTextColor.YELLOW, TextDecoration.BOLD)).build();
    }

    private static String withSign(String _word)
    {
        return SIGN + "(?i:" + Pattern.quote(_word) + ")";
    }

    private static boolean isEveryone(MatchResult _match)
    {
        return _match.group().equalsIgnoreCase(SIGN + EVERYONE);
    }

    private String nameOf(MatchResult _match)
    {
        String word = _match.group();
        return m_names.get(simplify(word.startsWith(SIGN) ? word.substring(SIGN.length()) : word));
    }

    private static String simplify(String _name)
    {
        return _name.toLowerCase(Locale.ROOT);
    }
}
