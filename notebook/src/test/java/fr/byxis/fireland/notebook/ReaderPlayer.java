package fr.byxis.fireland.notebook;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.inventory.Book;
import net.kyori.adventure.pointer.Pointers;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * A player who keeps the books that open on their screen, and who reads in French. This class contains no test.
 */
public class ReaderPlayer extends PlayerMock
{
    private final List<Book> m_books = new ArrayList<>();
    private final List<String> m_titles = new ArrayList<>();

    /**
     * Create the player.
     *
     * @param _server the server
     */
    public ReaderPlayer(ServerMock _server)
    {
        super(_server, "Anna");
    }

    @Override
    public Pointers pointers()
    {
        return Pointers.builder().withStatic(Identity.UUID, getUniqueId()).withStatic(Identity.LOCALE, Locale.FRENCH).build();
    }

    @Override
    public void showTitle(Title _title)
    {
        m_titles.add(read(_title.title()) + " / " + read(_title.subtitle()));
    }

    @Override
    public void openBook(Book _book)
    {
        m_books.add(_book);
    }

    /**
     * Get the books that opened.
     *
     * @return the books, from the first to the last
     */
    public List<Book> books()
    {
        return List.copyOf(m_books);
    }

    /**
     * Read the last book that opened.
     *
     * @return the text of each page
     */
    public List<String> lastPages()
    {
        return m_books.getLast().pages().stream().map(ReaderPlayer::read).toList();
    }

    /**
     * Get the titles shown on the screen.
     *
     * @return each title, with its second line after a slash
     */
    public List<String> titles()
    {
        return List.copyOf(m_titles);
    }

    private static String read(Component _text)
    {
        return PlainTextComponentSerializer.plainText().serialize(_text);
    }
}
