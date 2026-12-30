package fr.byxis.fireland.faction.bunker;

import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.WorldEditException;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.extent.clipboard.Clipboard;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormat;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardFormats;
import com.sk89q.worldedit.extent.clipboard.io.ClipboardReader;
import com.sk89q.worldedit.function.entity.ExtentEntityCopy;
import com.sk89q.worldedit.function.operation.ForwardExtentCopy;
import com.sk89q.worldedit.function.operation.Operation;
import com.sk89q.worldedit.function.operation.Operations;
import com.sk89q.worldedit.function.visitor.EntityVisitor;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.math.transform.Identity;
import com.sk89q.worldedit.regions.CuboidRegion;
import com.sk89q.worldedit.util.SideEffect;
import com.sk89q.worldedit.util.SideEffectSet;
import fr.byxis.fireland.faction.bunker.BuildQueue.Progress;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Deque;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.stream.Stream;
import org.bukkit.Bukkit;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

/**
 * Pastes one schematic in short steps, unless it already stands at its place. The file is read and the chunks are loaded in
 * the background. The place has no mark while it is half built, so after a crash it is built again. The
 * blocks do not update their neighbours, because a torch would fall before its wall is there, and the entities come last for
 * the same reason.
 */
class SitePaste implements Supplier<Progress>
{
    private final Plugin m_plugin;
    private final Path m_file;
    private final Location m_corner;
    private final DyeColor m_color;
    private final BiConsumer<World, BoundingBox> m_cleaner;
    private final Consumer<Boolean> m_onEnd;
    private SiteGround m_mark;
    private CompletableFuture<Clipboard> m_reading;
    private Clipboard m_clipboard;
    private BoundingBox m_site;
    private SiteGround m_ground;
    private Deque<SiteCell> m_cells;

    /**
     * Prepare a paste.
     *
     * @param _plugin  the plugin that keeps the chunks loaded
     * @param _file    the schematic
     * @param _corner  the place
     * @param _color   the color of the faction
     * @param _cleaner removes the entities before the paste
     * @param _onEnd   receives whether the schematic stands at the place
     */
    SitePaste(Plugin _plugin, Path _file, Location _corner, DyeColor _color, BiConsumer<World, BoundingBox> _cleaner,
            Consumer<Boolean> _onEnd)
    {
        this.m_plugin = _plugin;
        this.m_file = _file;
        this.m_corner = _corner;
        this.m_color = _color;
        this.m_cleaner = _cleaner;
        this.m_onEnd = _onEnd;
    }

    @Override
    public Progress get()
    {
        try
        {
            return advance();
        }
        catch (IOException | WorldEditException | RuntimeException e)
        {
            m_plugin.getLogger().log(Level.SEVERE, "The schematic " + m_file + " cannot be pasted", e);
            return end(false);
        }
    }

    private Progress advance() throws IOException, WorldEditException
    {
        if (m_mark == null)
        {
            m_mark = new SiteGround(m_plugin, m_corner.getWorld(), BoundingBox.of(m_corner, m_corner));
        }
        if (!m_mark.isLoaded())
        {
            return Progress.WAITING;
        }
        if (m_reading == null)
        {
            if (SiteMark.isBuilt(m_corner, m_file, m_color))
            {
                return end(true);
            }
            m_reading = CompletableFuture.supplyAsync(this::read,
                    task -> Bukkit.getScheduler().runTaskAsynchronously(m_plugin, task));
        }
        if (!m_reading.isDone())
        {
            return Progress.WAITING;
        }
        if (m_ground == null)
        {
            m_clipboard = m_reading.join();
            m_site = siteOf(m_clipboard);
            m_ground = new SiteGround(m_plugin, m_corner.getWorld(), m_site);
        }
        return m_ground.isLoaded() ? build() : Progress.WAITING;
    }

    private Progress build() throws IOException, WorldEditException
    {
        if (m_cells == null)
        {
            SiteMark.remove(m_corner);
            m_cleaner.accept(m_corner.getWorld(), m_site);
            m_cells = SiteCell.cut((int) m_site.getWidthX(), (int) m_site.getHeight(), (int) m_site.getWidthZ());
        }
        else if (!m_cells.isEmpty())
        {
            paste(m_cells.remove());
        }
        else
        {
            pasteEntities();
            SiteMark.write(m_corner, m_file, m_color);
            return end(true);
        }
        return Progress.MORE;
    }

    private Clipboard read()
    {
        ClipboardFormat format = ClipboardFormats.findByFile(m_file.toFile());
        if (format == null)
        {
            throw new IllegalStateException("It is missing, or it is not a schematic");
        }
        try (ClipboardReader reader = format.getReader(Files.newInputStream(m_file)))
        {
            return reader.read();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    private BoundingBox siteOf(Clipboard _clipboard)
    {
        World world = m_corner.getWorld();
        BlockVector3 first = _clipboard.getMinimumPoint().subtract(_clipboard.getOrigin())
                .add(BukkitAdapter.asBlockVector(m_corner));
        return BoundingBox.of(BukkitAdapter.adapt(world, first),
                BukkitAdapter.adapt(world, first.add(_clipboard.getDimensions())));
    }

    private void paste(SiteCell _cell) throws WorldEditException
    {
        BlockVector3 first = m_clipboard.getMinimumPoint().add(_cell.x(), _cell.y(), _cell.z());
        BlockVector3 last = first.add(_cell.width() - 1, _cell.height() - 1, _cell.length() - 1);
        try (EditSession session = open())
        {
            ForwardExtentCopy copy = new ForwardExtentCopy(m_clipboard, new CuboidRegion(first, last),
                    m_clipboard.getOrigin(), new PaintedExtent(session, m_color), BukkitAdapter.asBlockVector(m_corner));
            copy.setCopyingEntities(false);
            Operations.complete(copy);
        }
    }

    private void pasteEntities() throws WorldEditException
    {
        try (EditSession session = open())
        {
            Operation copy = new EntityVisitor(m_clipboard.getEntities(m_clipboard.getRegion()).iterator(),
                    new ExtentEntityCopy(m_clipboard.getOrigin().toVector3(), session,
                            BukkitAdapter.asBlockVector(m_corner).toVector3(), new Identity()));
            Operations.complete(copy);
        }
    }

    private EditSession open()
    {
        EditSession session = WorldEdit.getInstance().newEditSession(BukkitAdapter.adapt(m_corner.getWorld()));
        session.setSideEffectApplier(SideEffectSet.none().with(SideEffect.LIGHTING, SideEffect.State.ON));
        return session;
    }

    private Progress end(boolean _isBuilt)
    {
        Stream.of(m_mark, m_ground).filter(Objects::nonNull).forEach(SiteGround::release);
        m_onEnd.accept(_isBuilt);
        return Progress.DONE;
    }
}
