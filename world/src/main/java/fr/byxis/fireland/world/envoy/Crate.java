package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.place.BlockPlace;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

/**
 * What the players see of a drop: the crate that falls under its parachute, then its block, the crate that the resource pack
 * draws over it, and the red smoke. Call every method on the main thread.
 */
class Crate
{
    private static final Material ITEM = Material.BARREL;
    private static final int PARACHUTE_MODEL = 2 * EnvoyKind.values().length + 1;
    private static final float PARACHUTE_SCALE = 1.9f;
    private static final float PARACHUTE_RISE = 2.575f;
    private static final double FALL_HEIGHT = 40;
    private static final float VIEW_RANGE = 3;
    private static final int SMOKE_HEIGHT = 150;
    private static final int SMOKE_STEP = 2;
    private static final double SMOKE_SPREAD = 0.3;
    private static final Color SMOKE_COLOR = Color.fromRGB(205, 40, 35);
    private static final float THINNEST_SMOKE = 1;
    private static final float THICKEST_SMOKE = 4;

    private final Material m_block;
    private final List<ItemDisplay> m_displays = new ArrayList<>();
    private boolean m_isFalling;

    Crate(Material _block)
    {
        this.m_block = _block;
    }

    void fall(BlockPlace _place, EnvoyKind _kind, double _remaining)
    {
        loaded(_place).ifPresent(location ->
        {
            Location position = location.clone().add(0, 0.5 + FALL_HEIGHT * _remaining, 0);
            if (!m_isFalling || !isShown())
            {
                hide();
                m_isFalling = true;
                m_displays.add(spawn(position, EnvoyKind.values().length + _kind.ordinal() + 1, 1, 0));
                m_displays.add(spawn(position, PARACHUTE_MODEL, PARACHUTE_SCALE, PARACHUTE_RISE));
            }
            m_displays.forEach(display -> display.teleport(position));
        });
    }

    void stand(BlockPlace _place, EnvoyKind _kind)
    {
        loaded(_place).ifPresent(location ->
        {
            Block block = location.getBlock();
            if (block.getType() != m_block)
            {
                block.setType(m_block, false);
            }
            if (m_isFalling)
            {
                hide();
                location.getWorld().playSound(location, Sound.BLOCK_ANVIL_LAND, SoundCategory.BLOCKS, 1, 0.5f);
            }
            if (!isShown())
            {
                hide();
                m_displays.add(spawn(location.clone().add(0, 0.5, 0), _kind.ordinal() + 1, 1, 0));
            }
        });
    }

    void smoke(BlockPlace _place, double _rise)
    {
        double rise = Math.min(1, _rise);
        double top = SMOKE_HEIGHT * rise * rise * (3 - 2 * rise);
        Particle.DustOptions smoke = new Particle.DustOptions(SMOKE_COLOR,
                THINNEST_SMOKE + (THICKEST_SMOKE - THINNEST_SMOKE) * (float) rise);
        loaded(_place).ifPresent(location ->
        {
            World world = location.getWorld();
            for (int height = 1; height <= top; height += SMOKE_STEP)
            {
                world.spawnParticle(Particle.DUST, location.getX(), location.getY() + height, location.getZ(), 1,
                        SMOKE_SPREAD, SMOKE_SPREAD, SMOKE_SPREAD, 0, smoke, true);
            }
        });
    }

    void remove(BlockPlace _place)
    {
        hide();
        _place.location().map(Location::getBlock).filter(block -> block.getType() == m_block)
                .ifPresent(block -> block.setType(Material.AIR, false));
    }

    void hide()
    {
        m_displays.forEach(ItemDisplay::remove);
        m_displays.clear();
        m_isFalling = false;
    }

    private boolean isShown()
    {
        return !m_displays.isEmpty() && m_displays.stream().allMatch(ItemDisplay::isValid);
    }

    private static Optional<Location> loaded(BlockPlace _place)
    {
        return _place.location().filter(Location::isChunkLoaded);
    }

    private static ItemDisplay spawn(Location _position, int _model, float _scale, float _rise)
    {
        ItemStack item = new ItemStack(ITEM);
        item.editMeta(meta -> meta.setCustomModelData(_model));
        return _position.getWorld().spawn(_position, ItemDisplay.class, display ->
        {
            display.setPersistent(false);
            display.setItemStack(item);
            display.setViewRange(VIEW_RANGE);
            display.setTeleportDuration((int) Envoys.ANIMATION_PERIOD_TICKS);
            display.setTransformation(new Transformation(new Vector3f(0, _rise, 0), new AxisAngle4f(),
                    new Vector3f(_scale, _scale, _scale), new AxisAngle4f()));
        });
    }
}
