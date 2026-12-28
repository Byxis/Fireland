package fr.byxis.fireland.survival.stealth;

import java.util.Set;
import org.bukkit.inventory.EquipmentSlot;

/**
 * What makes a player more or less visible at a given moment.
 *
 * @param isMoving    whether they changed place just before
 * @param isSneaking  whether they sneak
 * @param isRunning   whether they sprint, swim or climb
 * @param isInAir     whether they are off the ground, without flying or climbing
 * @param isEating    whether they just ate or drank
 * @param hasLamp     whether they hold a lamp that is on
 * @param camouflage  where they wear a piece of camouflage that is in season
 * @param isRevealed  whether they carry the item that reveals them
 */
public record Posture(boolean isMoving, boolean isSneaking, boolean isRunning, boolean isInAir, boolean isEating,
                      boolean hasLamp, Set<EquipmentSlot> camouflage, boolean isRevealed)
{
    /**
     * Copy the set.
     */
    public Posture
    {
        camouflage = Set.copyOf(camouflage);
    }
}
