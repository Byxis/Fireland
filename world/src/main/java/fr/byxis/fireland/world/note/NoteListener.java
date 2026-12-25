package fr.byxis.fireland.world.note;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.WorldPermission;
import java.util.List;
import java.util.function.BiConsumer;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Show a note to the player who clicks on it, and follow the notes that the staff places and breaks.
 */
public class NoteListener implements Listener
{
    private static final String AUTHOR = "Fireland";
    private static final float VOLUME = 0.1f;

    private final Notes m_notes;
    private final BiConsumer<Player, NotePlace> m_editor;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _notes    the notes
     * @param _editor   opens the window where a note is written
     * @param _messages the texts
     */
    public NoteListener(Notes _notes, BiConsumer<Player, NotePlace> _editor, Messages _messages)
    {
        this.m_notes = _notes;
        this.m_editor = _editor;
        this.m_messages = _messages;
    }

    /**
     * Open the clicked note as a book, and announce it if it has a name.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        if (_event.getAction() == Action.RIGHT_CLICK_BLOCK && _event.getHand() == EquipmentSlot.HAND
                && _event.getClickedBlock() != null)
        {
            NotePlace.of(_event.getClickedBlock()).ifPresent(place -> show(_event.getPlayer(), m_notes.at(place)));
        }
    }

    private void show(Player _player, Note _note)
    {
        _player.openBook(Book.book(m_messages.text(_player, WorldMessage.NOTE_TITLE), Component.text(AUTHOR),
                pagesFor(_player, _note)));
        _player.getWorld().playSound(_player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, SoundCategory.PLAYERS, VOLUME, 1);
        if (!_note.name().isEmpty() && !_note.french().isEmpty())
        {
            new NoteReadEvent(_player, _note.name()).callEvent();
        }
    }

    /**
     * Get what a player reads.
     *
     * @param _player the reader
     * @param _note   the note
     * @return the pages in the language of the reader, or one that says that nothing can be read
     */
    List<Component> pagesFor(Player _player, Note _note)
    {
        List<String> pages = NotePages.split(_note.textIn(m_messages.languageOf(_player)));
        return pages.isEmpty()
                ? List.of(m_messages.text(_player, WorldMessage.NOTE_UNREADABLE))
                : pages.stream().<Component>map(Component::text).toList();
    }

    /**
     * Ask the staff for the text of a new note.
     *
     * @param _event the placed block
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent _event)
    {
        Player player = _event.getPlayer();
        if (player.hasPermission(WorldPermission.NOTE_EDIT.path()))
        {
            NotePlace.of(_event.getBlockPlaced()).ifPresent(place -> m_editor.accept(player, place));
        }
    }

    /**
     * Refuse that a player in survival or adventure mode breaks a note.
     *
     * @param _event the broken block
     */
    @EventHandler(ignoreCancelled = true)
    public void onBreak(BlockBreakEvent _event)
    {
        if (_event.getPlayer().getGameMode() != GameMode.CREATIVE && NotePlace.of(_event.getBlock()).isPresent())
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Delete the text of a note that the staff broke.
     *
     * @param _event the broken block
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBroken(BlockBreakEvent _event)
    {
        NotePlace.of(_event.getBlock()).ifPresent(place -> m_notes.write(place, Note.EMPTY, () ->
        {
        }, () -> m_messages.error(_event.getPlayer(), WorldMessage.NOTE_NOT_SAVED)));
    }
}
