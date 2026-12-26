package fr.byxis.fireland.hub.map;

import java.text.Normalizer;
import java.util.Locale;
import java.util.regex.Pattern;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * A part of the world of the builders that will reach the real map in one go.
 *
 * @param name   its name, which is also the one of its files
 * @param area   its limits
 * @param state  its step
 * @param author who submitted it, empty before
 * @param reason why it was refused, empty otherwise
 */
public record MapZone(String name, Area area, ZoneState state, String author, String reason)
{
    /** The most letters in a name. */
    public static final int LENGTH = 32;

    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]{1," + LENGTH + "}");
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    private static final Pattern OTHERS = Pattern.compile("[^a-z0-9_]+");
    private static final Pattern EDGES = Pattern.compile("^-+|-+$");

    /**
     * Check the name, because a file is written with it.
     */
    public MapZone
    {
        if (!isName(name))
        {
            throw new IllegalArgumentException(name + " is not the name of a zone");
        }
    }

    /**
     * Create a zone that nobody submitted.
     *
     * @param _name its name
     * @param _area its limits
     */
    public MapZone(String _name, Area _area)
    {
        this(_name, _area, ZoneState.BUILDING, "", "");
    }

    /**
     * Tell if a text can be the name of a zone.
     *
     * @param _text the text
     * @return whether it only has small letters, digits, {@code -} and {@code _}, 32 at most
     */
    public static boolean isName(String _text)
    {
        return NAME.matcher(_text).matches();
    }

    /**
     * Change what a builder typed into the name of a zone, so they do not have to know the rules.
     *
     * @param _text the text, such as {@code Rue du Marché}
     * @return the name, such as {@code rue-du-marche}, or an empty text if nothing can be kept
     */
    public static String nameFrom(String _text)
    {
        String letters = ACCENTS.matcher(Normalizer.normalize(_text, Normalizer.Form.NFD)).replaceAll("");
        String name = OTHERS.matcher(letters.toLowerCase(Locale.ROOT)).replaceAll("-");
        String cut = name.substring(0, Math.min(name.length(), LENGTH));
        return EDGES.matcher(cut).replaceAll("");
    }

    /**
     * Insert the name of a zone in a text.
     *
     * @param _name the name
     * @return the placeholder {@code zone}
     */
    public static TagResolver placeholder(String _name)
    {
        return Placeholder.unparsed("zone", _name);
    }

    /**
     * Change the limits. The zone must be submitted again.
     *
     * @param _area the new limits
     * @return the zone
     */
    public MapZone resize(Area _area)
    {
        return new MapZone(name, _area);
    }

    /**
     * Ask for the review.
     *
     * @param _author who asks for it
     * @return the zone
     */
    public MapZone submit(String _author)
    {
        return new MapZone(name, area, ZoneState.SUBMITTED, _author, "");
    }

    /**
     * Accept the zone for the next update.
     *
     * @return the zone
     */
    public MapZone approve()
    {
        return new MapZone(name, area, ZoneState.APPROVED, author, "");
    }

    /**
     * Give the zone back to the builders.
     *
     * @param _reason what they must change
     * @return the zone
     */
    public MapZone refuse(String _reason)
    {
        return new MapZone(name, area, ZoneState.REFUSED, author, _reason);
    }
}
