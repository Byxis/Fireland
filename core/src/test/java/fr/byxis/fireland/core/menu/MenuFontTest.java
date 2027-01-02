package fr.byxis.fireland.core.menu;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MenuFontTest
{
    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"1200$|30", "Niv. 0|26", "L'Etat|28", "Il|7", "kit|11"})
    void theTextIsAsWideAsTheGameWritesIt(String _text, int _width)
    {
        assertEquals(_width, MenuFont.TEXT.widthOf(_text));
    }
}
