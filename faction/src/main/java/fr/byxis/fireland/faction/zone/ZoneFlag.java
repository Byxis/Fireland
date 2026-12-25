package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.faction.DyedMaterial;
import fr.byxis.fireland.faction.Faction;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.bukkit.DyeColor;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Directional;

/**
 * Paints the blocks around the mast of a zone. The glass and the wool on the ground are a clock that shows the points, and the
 * four banners have the color of the owner. A zone without these blocks is not changed.
 */
class ZoneFlag implements ZoneView
{
    private static final int RADIUS = 3;
    private static final int BANNER_HEIGHT = 6;
    private static final int SEARCHED_BLOCKS = 12;
    private static final int OWNER_PERCENT = 90;
    private static final double START_ANGLE = Math.PI / 4;
    private static final DyeColor FREE = DyeColor.WHITE;
    private static final List<Offset> GROUND = IntStream.rangeClosed(-RADIUS, RADIUS).boxed()
            .flatMap(x -> IntStream.rangeClosed(-RADIUS, RADIUS).mapToObj(z -> new Offset(x, z)))
            .filter(offset -> offset.x() != 0 || offset.z() != 0)
            .sorted(Comparator.comparingDouble(Offset::angle)).toList();
    private static final List<Offset> BANNERS = List.of(new Offset(1, 1), new Offset(1, -1), new Offset(-1, 1),
            new Offset(-1, -1));

    @Override
    public void show(ZoneState _state)
    {
        paint(_state.zone(), _state.owner(), _state.holder(), _state.percent());
    }

    @Override
    public void remove(Zone _zone)
    {
        paint(_zone, Optional.empty(), Optional.empty(), 0);
    }

    /**
     * Get the blocks that change of color.
     *
     * @param _zone the zone
     * @return the glass, the wool and the banners, or nothing without a mast
     */
    static Set<Block> blocksOf(Zone _zone)
    {
        return _zone.center().location().map(Location::getBlock).flatMap(ZoneFlag::groundOf).map(ground -> Stream.concat(
                GROUND.stream().map(offset -> offset.from(ground)).filter(ZoneFlag::isGround)
                        .flatMap(glass -> Stream.of(glass, below(glass))),
                BANNERS.stream().map(offset -> offset.from(ground).getRelative(0, BANNER_HEIGHT, 0))
                        .filter(block -> DyedMaterial.WALL_BANNER.matches(block.getType())))
                .collect(Collectors.toUnmodifiableSet())).orElseGet(Set::of);
    }

    private static void paint(Zone _zone, Optional<Faction> _owner, Optional<Faction> _holder, int _percent)
    {
        _zone.center().location().filter(ZoneFlag::isLoaded).map(Location::getBlock).ifPresent(center ->
                groundOf(center).ifPresent(ground ->
                {
                    paintGround(ground, colorOf(_holder), GROUND.size() * _percent / OWNER_PERCENT);
                    paintBanners(ground, colorOf(_owner));
                }));
    }

    private static void paintGround(Block _ground, DyeColor _color, int _painted)
    {
        for (int index = 0; index < GROUND.size(); index++)
        {
            Block glass = GROUND.get(index).from(_ground);
            if (isGround(glass))
            {
                DyeColor color = index < _painted ? _color : FREE;
                change(glass, DyedMaterial.STAINED_GLASS.of(color));
                change(below(glass), DyedMaterial.WOOL.of(color));
            }
        }
    }

    private static void paintBanners(Block _ground, DyeColor _color)
    {
        Material banner = DyedMaterial.WALL_BANNER.of(_color);
        for (Offset offset : BANNERS)
        {
            Block block = offset.from(_ground).getRelative(0, BANNER_HEIGHT, 0);
            if (block.getType() != banner && DyedMaterial.WALL_BANNER.matches(block.getType()))
            {
                Directional painted = (Directional) banner.createBlockData();
                painted.setFacing(((Directional) block.getBlockData()).getFacing());
                block.setBlockData((BlockData) painted, false);
            }
        }
    }

    private static Optional<Block> groundOf(Block _center)
    {
        return IntStream.range(0, SEARCHED_BLOCKS).mapToObj(depth -> _center.getRelative(0, -depth, 0))
                .filter(level -> GROUND.stream().anyMatch(offset -> isGround(offset.from(level)))).findFirst();
    }

    private static boolean isGround(Block _block)
    {
        return DyedMaterial.STAINED_GLASS.matches(_block.getType()) && DyedMaterial.WOOL.matches(below(_block).getType());
    }

    private static Block below(Block _block)
    {
        return _block.getRelative(0, -1, 0);
    }

    private static void change(Block _block, Material _material)
    {
        if (_block.getType() != _material)
        {
            _block.setType(_material, false);
        }
    }

    private static DyeColor colorOf(Optional<Faction> _faction)
    {
        return _faction.map(faction -> faction.color().dye()).orElse(FREE);
    }

    private static boolean isLoaded(Location _center)
    {
        return BANNERS.stream().allMatch(offset -> _center.clone()
                .add(offset.x() * RADIUS, 0, offset.z() * RADIUS).isChunkLoaded());
    }

    private record Offset(int x, int z)
    {
        private Block from(Block _center)
        {
            return _center.getRelative(x, 0, z);
        }

        private double angle()
        {
            double turned = Math.atan2(z, x) - START_ANGLE;
            return turned < 0 ? turned + 2 * Math.PI : turned;
        }
    }
}
