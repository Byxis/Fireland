package fr.byxis.fireland.faction;

import java.text.Normalizer;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A name that a faction may have. Two names that differ only by capitals or accents have the same key.
 *
 * @param text the name as the leader wrote it
 * @param key  what is compared with the other names
 */
public record FactionName(String text, String key)
{
    private static final int MAXIMUM_LENGTH = 16;
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    private static final Pattern ALLOWED = Pattern.compile("[\\p{L}0-9._-]{3," + MAXIMUM_LENGTH + "}");
    private static final Pattern ALLOWED_KEY = Pattern.compile("[a-z0-9._-]+");

    /**
     * Check a name.
     *
     * @param _text the name to check
     * @return the name, or empty if it is too short, too long, or if it has a forbidden character
     */
    public static Optional<FactionName> parse(String _text)
    {
        String text = Normalizer.normalize(_text, Normalizer.Form.NFC);
        String key = keyOf(text);
        return ALLOWED.matcher(text).matches() && ALLOWED_KEY.matcher(key).matches()
                ? Optional.of(new FactionName(text, key))
                : Optional.empty();
    }

    /**
     * Get what is compared in a name, which can be wrong.
     *
     * @param _text the name
     * @return the name without capitals and accents
     */
    public static String keyOf(String _text)
    {
        return ACCENTS.matcher(Normalizer.normalize(_text, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
