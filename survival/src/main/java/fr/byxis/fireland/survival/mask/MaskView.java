package fr.byxis.fireland.survival.mask;

import fr.byxis.fireland.survival.equipment.Durability;
import io.papermc.paper.datacomponent.DataComponentTypes;
import io.papermc.paper.datacomponent.item.Equippable;
import java.util.Objects;
import net.kyori.adventure.key.Key;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * What a player sees around the screen through a gas mask. The images are in the resource pack, and show more cracks as the mask
 * wears out.
 */
final class MaskView
{
    private static final String IMAGE = "misc/gas_mask_";
    private static final int WORN_OUT = 4;
    private static final double STEP = Durability.FULL / WORN_OUT;

    private MaskView()
    {
    }

    /**
     * Put the right image in a gas mask.
     *
     * @param _mask     the gas mask
     * @param _hasImage false for a player without the resource pack, whose screen would be filled by the missing image
     * @return true if the mask changed
     */
    static boolean update(ItemStack _mask, boolean _hasImage)
    {
        Equippable wanted = _hasImage ? showing(imageAt(Durability.of(_mask))) : null;
        if (Objects.equals(_mask.getData(DataComponentTypes.EQUIPPABLE), wanted))
        {
            return false;
        }
        if (wanted == null)
        {
            _mask.resetData(DataComponentTypes.EQUIPPABLE);
        }
        else
        {
            _mask.setData(DataComponentTypes.EQUIPPABLE, wanted);
        }
        return true;
    }

    /**
     * Choose the image of a gas mask.
     *
     * @param _durability what remains of it, in percent
     * @return an image with one more crack at 75, 50, 25 and 0 percent
     */
    static Key imageAt(double _durability)
    {
        return Key.key("fireland", IMAGE + (WORN_OUT - (int) Math.ceil(_durability / STEP)));
    }

    private static Equippable showing(Key _image)
    {
        return Equippable.equippable(EquipmentSlot.HEAD)
                .cameraOverlay(_image)
                .dispensable(false)
                .swappable(false)
                .damageOnHurt(false)
                .build();
    }
}
