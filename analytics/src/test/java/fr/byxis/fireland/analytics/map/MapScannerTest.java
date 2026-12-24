package fr.byxis.fireland.analytics.map;

import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.file.Path;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.world.WorldMock;

class MapScannerTest
{
    private static final MapLayer LAYER = new MapLayer("world", "surface");
    private static final MapArea AREA = new MapArea(0, 16, 0, 16, 1);

    @TempDir
    private Path m_folder;

    private MapScanner m_scanner;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_scanner = new MapScanner(MockBukkit.createMockPlugin(), new MapImages(m_folder));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void aScanThatCannotStartDoesNotCountAsRunning()
    {
        Executable start = () -> m_scanner.start(new TooLargeWorld(), LAYER, AREA, 0, 10, new SilentListener());

        assertThrows(OutOfMemoryError.class, start);
        assertThrows(OutOfMemoryError.class, start);
    }

    /**
     * A world whose map does not fit in the memory.
     */
    private static final class TooLargeWorld extends WorldMock
    {
        @Override
        public int getMinHeight()
        {
            throw new OutOfMemoryError("The image is too large");
        }
    }

    /**
     * A listener that says nothing.
     */
    private static final class SilentListener implements ScanListener
    {
        @Override
        public void onProgress(int _percent)
        {
        }

        @Override
        public void onCompleted(Duration _duration)
        {
        }

        @Override
        public void onSaveFailed()
        {
        }
    }
}
