package fr.byxis.fireland.core.menu;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

/**
 * Find what a menu draws and the resource pack does not have. A missing file shows as black and purple squares in the game.
 */
public final class ResourcePack
{
    private static final String NAMESPACE = "fireland";
    private static final Path ROOT = Path.of("..", "resource-pack", "assets", NAMESPACE);

    private ResourcePack()
    {
    }

    /**
     * Check the menu that a player looks at, as if they had loaded the pack.
     *
     * @param _player the player
     * @return the names of the missing fonts, characters and models
     */
    public static Set<String> missingFor(Player _player)
    {
        Menu menu = (Menu) _player.getOpenInventory().getTopInventory().getHolder();
        Set<String> missing = new TreeSet<>();
        checkFonts(menu.drawnTitle(Component.empty()), missing);
        menu.drawnButtons().values().stream()
                .map(MenuButton::model)
                .filter(model -> model != null && !Files.exists(ROOT.resolve("items/menu/" + model.name() + ".json")))
                .forEach(model -> missing.add(model.name()));
        return missing;
    }

    /**
     * Read what is written on the drawing of the menu that a player looks at.
     *
     * @param _player the player
     * @return the characters of the drawn title
     */
    public static String writtenOn(Player _player)
    {
        Menu menu = (Menu) _player.getOpenInventory().getTopInventory().getHolder();
        return PlainTextComponentSerializer.plainText().serialize(menu.drawnTitle(Component.empty()));
    }

    /**
     * Read a file of the pack.
     *
     * @param _file the path from the folder of the namespace
     * @return its content
     */
    static JsonObject read(String _file)
    {
        try
        {
            return new Gson().fromJson(Files.readString(ROOT.resolve(_file)), JsonObject.class);
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException(exception);
        }
    }

    /**
     * Find a texture of the pack.
     *
     * @param _name its name in a font or a model
     * @return the file
     */
    static Path texture(String _name)
    {
        return ROOT.resolve("textures").resolve(Key.key(_name).value());
    }

    private static void checkFonts(Component _text, Set<String> _missing)
    {
        Key font = _text.font();
        if (font != null && font.namespace().equals(NAMESPACE) && _text instanceof TextComponent text)
        {
            Path file = ROOT.resolve("font").resolve(font.value() + ".json");
            String known = Files.exists(file) ? charactersOf(read("font/" + font.value() + ".json")) : "";
            text.content().chars().filter(letter -> known.indexOf(letter) < 0)
                    .forEach(letter -> _missing.add(font.value() + " " + Character.getName(letter)));
        }
        _text.children().forEach(child -> checkFonts(child, _missing));
    }

    private static String charactersOf(JsonObject _font)
    {
        StringBuilder characters = new StringBuilder();
        for (JsonElement provider : _font.getAsJsonArray("providers"))
        {
            JsonObject values = provider.getAsJsonObject();
            if (values.has("chars"))
            {
                values.getAsJsonArray("chars").forEach(row -> characters.append(row.getAsString()));
            }
            else
            {
                values.getAsJsonObject("advances").keySet().forEach(characters::append);
            }
        }
        return characters.toString();
    }
}
