package fr.byxis.fireland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.items.ItemFile;
import fr.byxis.fireland.nest.file.NestFiles;
import fr.byxis.fireland.nest.file.NestInstaller;
import fr.byxis.fireland.nest.file.NestReader;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class ShippedNestsTest
{
    @TempDir
    private Path m_folder;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void everyKeyAndTrophyIsInTheCatalog()
    {
        NestInstaller installer = new NestInstaller(m_folder, m_folder.resolve("essaim.yml"));
        installer.install();
        Set<String> items = ItemFile.load(m_folder, getClass().getClassLoader()).categories().keySet();
        NestFiles files = new NestFiles(installer.folder(), new NestReader(items::contains, monster -> true));

        List<String> unknown = files.readAll().values().stream().flatMap(reading -> reading.mistakes().stream())
                .filter(mistake -> mistake.contains("catalog")).toList();

        assertTrue(items.contains("crypt_key"));
        assertEquals(List.of(), unknown);
    }
}
