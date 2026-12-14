package fr.byxis.fireland.core.command;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CommandCaseTest
{
    private final CommandCase m_case = new CommandCase();

    @BeforeEach
    void setUp()
    {
        m_case.add(LiteralArgumentBuilder.literal("bank")
                .then(LiteralArgumentBuilder.literal("see")
                        .then(RequiredArgumentBuilder.argument("player", StringArgumentType.word())
                                .then(LiteralArgumentBuilder.literal("confirm"))))
                .build(), List.of("banque"));
    }

    @Test
    void writesTheNamesOfTheCommandInLowerCase()
    {
        assertEquals("bank see", m_case.correct("Bank SEE"));
        assertEquals("banque see", m_case.correct("BANQUE See"));
    }

    @Test
    void keepsTheValuesOfThePlayer()
    {
        assertEquals("bank see Byxis_ confirm", m_case.correct("Bank See Byxis_ Confirm"));
        assertEquals("bank Unknown Word", m_case.correct("bank Unknown Word"));
    }

    @Test
    void onlyCorrectsTheNameOfTheOtherCommands()
    {
        assertEquals("msg Byxis_ Hello You", m_case.correct("MSG Byxis_ Hello You"));
        assertEquals("", m_case.correct(""));
        assertEquals("bank  see", m_case.correct("Bank  see"));
    }
}
