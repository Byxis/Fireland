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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Deque;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

/**
 * Pastes one schematic in short steps. The place has no mark while it is half built, so after a crash it is built again. The
 * blocks do not update their neighbours, because a torch would fall before its wall is there, and the entities come last for
 * the same reason.
 */
class SitePaste implements Supplier<Progress>
{
    private final Plugin m_plugin;
    private final Path m_file;
    private final Location m_corner;
    private final BiConsumer<World, BoundingBox> m_cleaner;
    private final Consumer<Boolean> m_onEnd;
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
     * @param _cleaner removes the entities before the paste
     * @param _onEnd   receives whether the schematic stands at the place
     */
    SitePaste(Plugin _plugin, Path _file, Location _corner, BiConsumer<World, BoundingBox> _cleaner,
            Consumer<Boolean> _onEnd)
    {
        this.m_plugin = _plugin;
        this.m_file = _file;
        this.m_corner = _corner;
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
        if (m_ground == null)
        {
            read();
            return Progress.WAITING;
        }
        if (!m_ground.isLoaded())
        {
            return Progress.WAITING;
        }
        if (m_cells == null)
        {
            if (SiteMark.isBuilt(m_corner, m_file))
            {
                return end(true);
            }
            SiteMark.remove(m_corner);
            m_cleaner.accept(m_corner.getWorld(), m_site);
            m_cells = SiteCell.cut((int) m_site.getWidthX(), (int) m_site.getHeight(), (int) m_site.getWidthZ());
        }
        if (!m_cells.isEmpty())
        {
            paste(m_cells.remove());
            return Progress.MORE;
        }
        pasteEntities();
        SiteMark.write(m_corner, m_file);
        return end(true);
    }

    private void read() throws IOException
    {
        ClipboardFormat format = ClipboardFormats.findByFile(m_file.toFile());
        if (format == null)
        {
            throw new IOException("It is missing, or it is not a schematic");
        }
        try (ClipboardReader reader = format.getReader(Files.newInputStream(m_file)))
        {
            m_clipboard = reader.read();
        }
        World world = m_corner.getWorld();
        BlockVector3 first = m_clipboard.getMinimumPoint().subtract(m_clipboard.getOrigin())
                .add(BukkitAdapter.asBlockVector(m_corner));
        m_site = BoundingBox.of(BukkitAdapter.adapt(world, first),
                BukkitAdapter.adapt(world, first.add(m_clipboard.getDimensions())));
        m_ground = new SiteGround(m_plugin, world, m_site.clone().union(m_corner));
    }

    private void paste(SiteCell _cell) throws WorldEditException
    {
        BlockVector3 first = m_clipboard.getMinimumPoint().add(_cell.x(), _cell.y(), _cell.z());
        BlockVector3 last = first.add(_cell.width() - 1, _cell.height() - 1, _cell.length() - 1);
        try (EditSession session = open())
        {
            ForwardExtentCopy copy = new ForwardExtentCopy(m_clipboard, new CuboidRegion(first, last),
                    m_clipboard.getOrigin(), session, BukkitAdapter.asBlockVector(m_corner));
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
        if (m_ground != null)
        {
            m_ground.release();
        }
        m_onEnd.accept(_isBuilt);
        return Progress.DONE;
    }
}
