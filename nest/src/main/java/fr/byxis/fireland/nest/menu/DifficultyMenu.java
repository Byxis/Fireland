package fr.byxis.fireland.nest.menu;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.DifficultyBonus;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.NestSettings;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The choice of the difficulty, which starts the expedition.
 */
public class DifficultyMenu
{
    private static final int ROWS = 3;
    private static final int FIRST_SLOT = 10;
    private static final int SPACE = 3;
    private static final List<Material> ICONS = List.of(Material.PLAYER_HEAD, Material.SKELETON_SKULL,
            Material.WITHER_SKELETON_SKULL);

    private final ExpeditionService m_expeditions;
    private final NestSettings m_settings;
    private final NestLinks m_links;
    private final EntryMessages m_refusals;
    private final NestTexts m_texts;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _expeditions the groups
     * @param _settings    what each difficulty adds
     * @param _links       tells if the blood moon is up
     * @param _refusals    explains the refusals
     * @param _messages    the texts
     */
    public DifficultyMenu(ExpeditionService _expeditions, NestSettings _settings, NestLinks _links,
            EntryMessages _refusals, Messages _messages)
    {
        this.m_expeditions = _expeditions;
        this.m_settings = _settings;
        this.m_links = _links;
        this.m_refusals = _refusals;
        this.m_texts = new NestTexts(_messages);
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the menu.
     *
     * @param _leader the leader of the group
     * @param _group  the group
     * @param _back   opens the previous menu
     */
    public void open(Player _leader, Expedition _group, Consumer<MenuClick> _back)
    {
        Menu menu = new Menu(m_texts.of(_leader, NestMessage.DIFFICULTY_TITLE, NestTexts.name(_leader, _group.nest())),
                ROWS);
        m_layout.apply(menu, _leader, _back);
        for (Difficulty difficulty : Difficulty.values())
        {
            menu.set(FIRST_SLOT + SPACE * difficulty.ordinal(), new MenuButton(MenuIcon.of(
                    ICONS.get(difficulty.ordinal()), m_texts.of(_leader, difficulty), lines(_leader, difficulty)),
                    click -> start(click.player(), _group, difficulty)));
        }
        menu.open(_leader);
    }

    private Component[] lines(Player _player, Difficulty _difficulty)
    {
        DifficultyBonus bonus = m_settings.bonuses().get(_difficulty);
        List<Component> lines = new ArrayList<>();
        lines.add(m_texts.of(_player, _difficulty.isForgiving() ? NestMessage.DIFFICULTY_FORGIVING
                : NestMessage.DIFFICULTY_DEADLY));
        lines.add(m_texts.of(_player, _difficulty.isForgiving() ? NestMessage.DIFFICULTY_CAN_LEAVE
                : NestMessage.DIFFICULTY_NO_WAY_OUT));
        if (bonus.lootPoints() > 0)
        {
            lines.add(m_texts.of(_player, NestMessage.DIFFICULTY_LOOTS));
        }
        if (bonus.tokens() > 0)
        {
            lines.add(m_texts.of(_player, NestMessage.DIFFICULTY_TOKENS,
                    Placeholders.number("tokens", bonus.tokens())));
        }
        if (_difficulty == Difficulty.BLOOD_MOON && !m_links.isBloodMoon().getAsBoolean())
        {
            lines.add(m_texts.of(_player, NestMessage.DIFFICULTY_WAIT_FOR_MOON));
        }
        return lines.toArray(Component[]::new);
    }

    private void start(Player _player, Expedition _group, Difficulty _difficulty)
    {
        if (_group.isLedBy(_player.getUniqueId()))
        {
            m_expeditions.start(_group, _difficulty).ifPresent(refusal -> m_refusals.refuse(_player, refusal));
        }
        if (_group.state() != Expedition.State.HALL)
        {
            _player.closeInventory();
        }
    }
}
