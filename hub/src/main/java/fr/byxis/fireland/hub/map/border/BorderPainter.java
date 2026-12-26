package fr.byxis.fireland.hub.map.border;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.map.MapZoneMessage;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws the borders with displays that one builder sees. They are never saved, and their mark keeps them out of the updates.
 */
public class BorderPainter
{
    private static final float POST_WIDTH = 0.18f;
    /** The game gives the color of the fog to a display whose ends are far away, so a post cannot have the height of the world. */
    private static final float POST_HEIGHT = 96;
    private static final float WALL_HEIGHT = 3;
    /** The size of the background of a space, which becomes the wall. */
    private static final float SPACE_WIDTH = 8;
    private static final float SPACE_HEIGHT = 4;
    private static final float SPACE_SHIFT = 0.4f;
    private static final float NAME_SIZE = 2.6f;
    private static final float VIEW_RANGE = 8;
    private static final Display.Brightness BRIGHT = new Display.Brightness(15, 15);
    private static final float QUARTER_TURN = (float) (Math.PI / 2);

    private final Plugin m_plugin;
    private final NamespacedKey m_key;
    private final Messages m_messages;

    /**
     * Create the painter.
     *
     * @param _plugin   the plugin that marks the displays
     * @param _messages the texts
     */
    public BorderPainter(Plugin _plugin, Messages _messages)
    {
        this.m_plugin = _plugin;
        this.m_key = new NamespacedKey(_plugin, "zone-border");
        this.m_messages = _messages;
    }

    /**
     * Draw a piece for one builder.
     *
     * @param _player the builder
     * @param _shape  the piece
     * @return the displays, to remove later
     */
    Collection<Entity> paint(Player _player, BorderShape _shape)
    {
        return switch (_shape)
        {
            case BorderShape.Post post -> List.of(paint(_player, post));
            case BorderShape.Wall wall -> List.of(side(_player, wall, true), side(_player, wall, false));
            case BorderShape.Name name -> List.of(paint(_player, name));
        };
    }

    private Entity paint(Player _player, BorderShape.Post _post)
    {
        Location place = new Location(_player.getWorld(), _post.x(), _post.y(), _post.z());
        return spawn(_player, place, BlockDisplay.class, post ->
        {
            post.setBlock(_post.color().post().createBlockData());
            post.setTransformation(new Transformation(new Vector3f(-POST_WIDTH / 2, 0, -POST_WIDTH / 2), new Quaternionf(),
                    new Vector3f(POST_WIDTH, POST_HEIGHT, POST_WIDTH), new Quaternionf()));
        });
    }

    /**
     * Draw one side of a wall, because a text is only seen from the front.
     *
     * @param _player  the builder
     * @param _wall    the wall
     * @param _isFront whether it is the side seen from the south or from the west
     * @return the display
     */
    private Entity side(Player _player, BorderShape.Wall _wall, boolean _isFront)
    {
        int shift = _isFront ? 0 : _wall.length();
        Location place = new Location(_player.getWorld(), _wall.x() + (_wall.isEast() ? shift : 0), _wall.y(),
                _wall.z() + (_wall.isEast() ? 0 : shift));
        float turn = (_wall.isEast() ? 0 : -QUARTER_TURN) + (_isFront ? 0 : 2 * QUARTER_TURN);
        return spawn(_player, place, TextDisplay.class, side ->
        {
            side.text(Component.text(" "));
            side.setBackgroundColor(_wall.color().wall());
            Quaternionf rotation = new Quaternionf().rotateY(turn);
            side.setTransformation(new Transformation(rotation.transform(new Vector3f(SPACE_SHIFT * _wall.length(), 0, 0)),
                    rotation, new Vector3f(SPACE_WIDTH * _wall.length(), SPACE_HEIGHT * WALL_HEIGHT, 1), new Quaternionf()));
        });
    }

    private Entity paint(Player _player, BorderShape.Name _name)
    {
        Location place = new Location(_player.getWorld(), _name.x(), _name.y(), _name.z());
        return spawn(_player, place, TextDisplay.class, name ->
        {
            name.text(m_messages.text(_player, MapZoneMessage.BORDER_NAME, Placeholder.unparsed("zone", _name.zone()),
                    Placeholder.component("state", m_messages.text(_player, _name.state().title())
                            .color(BorderColor.of(_name.state()).text()))));
            name.setBillboard(Display.Billboard.CENTER);
            name.setTransformation(new Transformation(new Vector3f(), new Quaternionf(),
                    new Vector3f(NAME_SIZE, NAME_SIZE, NAME_SIZE), new Quaternionf()));
        });
    }

    private <T extends Display> T spawn(Player _player, Location _place, Class<T> _type, Consumer<T> _look)
    {
        T display = _place.getWorld().spawn(_place, _type, created ->
        {
            created.setVisibleByDefault(false);
            created.setPersistent(false);
            created.setBrightness(BRIGHT);
            created.setViewRange(VIEW_RANGE);
            created.getPersistentDataContainer().set(m_key, PersistentDataType.BOOLEAN, true);
            _look.accept(created);
        });
        _player.showEntity(m_plugin, display);
        return display;
    }
}
