package fr.byxis.fireland.core.item;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

/**
 * The items of WeaponMechanics: weapons, ammunition, attachments, and the objects described with them. They are
 * recognized by the hidden data that WeaponMechanics writes, so the ones found in a chest are recognized too.
 */
public class WeaponItemProvider implements ItemProvider
{
    private static final String NAMESPACE = "weaponmechanics";
    private static final NamespacedKey WEAPON = new NamespacedKey(NAMESPACE, "weapon-title");
    private static final NamespacedKey AMMUNITION = new NamespacedKey(NAMESPACE, "ammo-name");
    private static final NamespacedKey IS_MAGAZINE = new NamespacedKey(NAMESPACE, "ammo-magazine");
    private static final NamespacedKey ATTACHMENT = new NamespacedKey(NAMESPACE, "attachment-title");

    private final Map<String, MechanicsItem> m_items;
    private final Map<MechanicsItem, String> m_identifiers;
    private final MechanicsItemFactory m_factory;

    /**
     * Create the source.
     *
     * @param _items   the items, by identifier
     * @param _factory what creates them
     */
    public WeaponItemProvider(Map<String, MechanicsItem> _items, MechanicsItemFactory _factory)
    {
        this.m_items = Map.copyOf(_items);
        this.m_identifiers = _items.entrySet().stream()
                .collect(Collectors.toMap(Map.Entry::getValue, Map.Entry::getKey));
        this.m_factory = _factory;
    }

    @Override
    public Optional<ItemStack> create(String _id)
    {
        return Optional.ofNullable(m_items.get(_id)).flatMap(m_factory::create);
    }

    @Override
    public Optional<String> identify(ItemStack _item)
    {
        return read(_item).map(m_identifiers::get);
    }

    private static Optional<MechanicsItem> read(ItemStack _item)
    {
        return title(_item, WEAPON).map(title -> new MechanicsItem(MechanicsKind.WEAPON, title))
                .or(() -> title(_item, AMMUNITION).map(title -> new MechanicsItem(ammunitionKind(_item), title)))
                .or(() -> title(_item, ATTACHMENT).map(title -> new MechanicsItem(MechanicsKind.ATTACHMENT, title)));
    }

    private static Optional<String> title(ItemStack _item, NamespacedKey _key)
    {
        return Optional.ofNullable(_item.getPersistentDataContainer().get(_key, PersistentDataType.STRING));
    }

    private static MechanicsKind ammunitionKind(ItemStack _item)
    {
        int magazine = _item.getPersistentDataContainer().getOrDefault(IS_MAGAZINE, PersistentDataType.INTEGER, 0);
        return magazine == 1 ? MechanicsKind.MAGAZINE : MechanicsKind.BULLET;
    }
}
