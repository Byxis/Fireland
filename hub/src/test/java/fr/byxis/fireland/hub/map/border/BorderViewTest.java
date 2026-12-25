package fr.byxis.fireland.hub.map.border;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.hub.map.Area;
import fr.byxis.fireland.hub.map.MapZone;
import fr.byxis.fireland.hub.map.ZoneState;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class BorderViewTest
{
    private static final int GROUND = 70;
    private static final MapZone HARBOR = new MapZone("harbor", new Area(0, 0, 29, 19));

    private static BorderShape post(int _x, int _z)
    {
        return new BorderShape.Post(_x, 48, _z, BorderColor.BUILDING);
    }

    private static BorderShape wall(int _x, int _z, int _length, boolean _isEast)
    {
        return new BorderShape.Wall(_x, GROUND, _z, _length, _isEast, BorderColor.BUILDING);
    }

    @Test
    void aBuilderInsideSeesTheBorderWithoutTheName()
    {
        assertEquals(Set.of(post(0, 0), post(30, 0), post(0, 20), post(30, 20),
                        wall(0, 0, 30, true), wall(0, 20, 30, true), wall(0, 0, 20, false), wall(30, 0, 20, false)),
                new BorderView(5, GROUND, 5).of(List.of(HARBOR)));
    }

    @Test
    void aBuilderOutsideReadsTheNameOnTheNearestSide()
    {
        Set<BorderShape> shapes = new BorderView(-20, GROUND, 5).of(List.of(HARBOR));

        assertEquals(List.of(new BorderShape.Name("harbor", ZoneState.BUILDING, 0, GROUND + 5, 8)),
                shapes.stream().filter(BorderShape.Name.class::isInstance).toList());
    }

    @Test
    void aFarZoneIsNotDrawn()
    {
        assertEquals(Set.of(), new BorderView(-65, GROUND, 5).of(List.of(HARBOR)));
    }

    @Test
    void onlyTheClosePartOfALongWallIsDrawn()
    {
        List<BorderShape> shapes = new BorderView(200, GROUND, 5).around(new Area(0, 0, 399, 199), BorderColor.BUILDING);

        assertEquals(List.of(wall(152, 0, 96, true)), shapes.stream().filter(BorderShape.Wall.class::isInstance).toList());
    }

    @Test
    void theColorFollowsTheState()
    {
        assertEquals(BorderColor.BUILDING, BorderColor.of(ZoneState.BUILDING));
        assertEquals(BorderColor.SUBMITTED, BorderColor.of(ZoneState.SUBMITTED));
        assertEquals(BorderColor.REFUSED, BorderColor.of(ZoneState.REFUSED));
        assertEquals(BorderColor.APPROVED, BorderColor.of(ZoneState.APPROVED));
    }
}
