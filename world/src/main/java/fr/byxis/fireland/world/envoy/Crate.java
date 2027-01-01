package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.place.BlockPlace;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * What the players see of a drop: its block, the crate that the resource pack draws over it, and the red smoke. Call every
 * method on the main thread.
 */
class Crate
{
    private static final Material ITEM = Material.BARREL;
    private static final int MODEL = 1;
    private static final float VIEW_RANGE = 2;
    private static final int SMOKE_HEIGHT = 80;
    private static final int SMOKE_STEP = 2;
    private static final double SMOKE_SPREAD = 0.3;
    private static final Particle.DustOptions SMOKE = new Particle.DustOptions(Color.fromRGB(205, 40, 35), 4);

    private final Material m_block;
    private @Nullable ItemDisplay m_display;

    Crate(Material _block)
    {
        this.m_block = _block;
    }

    void draw(BlockPlace _place)
    {
        _place.location().filter(location -> location.isChunkLoaded()).ifPresent(location ->
        {
            Block block = location.getBlock();
            if (block.getType() != m_block)
            {
                block.setType(m_block, false);
            }
            if (m_display == null || !m_display.isValid())
            {
                m_display = spawn(location.clone().add(0, 0.5, 0));
            }
        });
    }

    void smoke(BlockPlace _place, double _rise)
    {
        double top = SMOKE_HEIGHT * Math.min(1, _rise);
        _place.location().filter(location -> location.isChunkLoaded()).ifPresent(location ->
        {
            World world = location.getWorld();
            for (int height = 1; height <= top; height += SMOKE_STEP)
            {
                world.spawnParticle(Particle.DUST, location.getX(), location.getY() + height, location.getZ(), 1,
                        SMOKE_SPREAD, SMOKE_SPREAD, SMOKE_SPREAD, 0, SMOKE, true);
            }
        });
    }

    void remove(BlockPlace _place)
    {
        if (m_display != null)
        {
            m_display.remove();
            m_display = null;
        }
        _place.location().map(Location::getBlock).filter(block -> block.getType() == m_block)
                .ifPresent(block -> block.setType(Material.AIR, false));
    }

    void hide()
    {
        if (m_display != null)
        {
            m_display.remove();
            m_display = null;
        }
    }

    private static ItemDisplay spawn(Location _center)
    {
        ItemStack item = new ItemStack(ITEM);
        item.editMeta(meta -> meta.setCustomModelData(MODEL));
        return _center.getWorld().spawn(_center, ItemDisplay.class, display ->
        {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setViewRange(VIEW_RANGE);
        });
    }
}
