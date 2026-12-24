package fr.byxis.fireland.world.note;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class NotePagesTest
{
    private static final int PAGE = 14 * 19;

    @ParameterizedTest
    @ValueSource(strings = {"", "   ", "\n\n"})
    void aBlankTextHasNoPage(String _text)
    {
        assertEquals(List.of(), NotePages.split(_text));
    }

    @Test
    void aShortTextIsOnePage()
    {
        assertEquals(List.of("The lab is under\nthe old church."), NotePages.split("  The lab is under\nthe old church. "));
    }

    @Test
    void neverCutsAWord()
    {
        String text = String.join(" ", Collections.nCopies(200, "survivor"));

        List<String> pages = NotePages.split(text);

        assertTrue(pages.size() > 1);
        assertEquals(text, String.join(" ", pages));
    }

    @Test
    void aPageHoldsFourteenFullLinesAndNoMore()
    {
        String line = "a".repeat(19);

        assertEquals(1, NotePages.split(String.join(" ", Collections.nCopies(14, line))).size());
        assertEquals(2, NotePages.split(String.join(" ", Collections.nCopies(15, line))).size());
    }

    @Test
    void aSpaceThatDoesNotFitStartsALine()
    {
        String line = "a".repeat(9) + " " + "b".repeat(9);

        assertEquals(1, NotePages.split(String.join(" ", Collections.nCopies(14, line))).size());
        assertEquals(2, NotePages.split(String.join(" ", Collections.nCopies(14, line + "b"))).size());
    }

    @Test
    void theLinesOfTheWriterCount()
    {
        List<String> pages = NotePages.split(String.join("\n", Collections.nCopies(15, "x")));

        assertEquals(List.of(String.join("\n", Collections.nCopies(14, "x")), "x"), pages);
    }

    @Test
    void keepsTheEmptyLinesInsideAPage()
    {
        assertEquals(List.of("one\n\ntwo"), NotePages.split("one\n\ntwo"));
    }

    @Test
    void aLongWordUsesSeveralLines()
    {
        String text = String.join("\n", Collections.nCopies(12, "x")) + "\n" + "a".repeat(39);

        List<String> pages = NotePages.split(text);

        assertEquals(2, pages.size());
        assertEquals("a".repeat(39), pages.getLast());
    }

    @Test
    void aWordLongerThanAPageIsCut()
    {
        assertEquals(List.of("a".repeat(PAGE), "aaa"), NotePages.split("a".repeat(PAGE + 3)));
    }
}
