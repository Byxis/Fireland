package fr.byxis.fireland.faction.bunker;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import org.bukkit.Material;

/**
 * The blocks of a bunker that produce items.
 */
public enum Machine
{
    /** Cooks the food. */
    KITCHEN(Material.SMOKER),
    /** Makes what repairs and loads the weapons. */
    WORKSHOP(Material.SMITHING_TABLE),
    /** Makes what heals. */
    LABORATORY(Material.BREWING_STAND);

    private final Material m_block;

    Machine(Material _block)
    {
        this.m_block = _block;
    }

    /**
     * Find a machine from its name in the file.
     *
     * @param _id the name
     * @return the machine, or empty if there is none
     */
    public static Optional<Machine> find(String _id)
    {
        return Arrays.stream(values()).filter(machine -> machine.id().equals(_id)).findFirst();
    }

    /**
     * Find a machine from its block.
     *
     * @param _block the block
     * @return the machine, or empty if this block is not one
     */
    public static Optional<Machine> of(Material _block)
    {
        return Arrays.stream(values()).filter(machine -> machine.m_block == _block).findFirst();
    }

    /**
     * Get the name used in the file and in the texts.
     *
     * @return the name
     */
    public String id()
    {
        return name().toLowerCase(Locale.ROOT);
    }
}
