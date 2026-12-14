package fr.byxis.fireland.economy.wallet;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Copy the money that EssentialsX kept before the version 6. Its files are left as they are.
 */
public class EssentialsMoney
{
    private static final String EXTENSION = ".yml";
    private static final String MONEY = "money";

    private final PurseRepository m_repository;
    private final Logger m_logger;

    /**
     * Create the copy.
     *
     * @param _repository writes the balances
     * @param _logger     where the result is written
     */
    public EssentialsMoney(PurseRepository _repository, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_logger = _logger;
    }

    /**
     * Copy every balance, or nothing if one part fails. This does nothing once Fireland knows the money of a player. It
     * blocks, so call it when the server starts.
     *
     * @param _folder the folder that has one file for each player
     */
    public void copy(Path _folder)
    {
        if (!Files.isDirectory(_folder) || !m_repository.load().isEmpty())
        {
            return;
        }
        Map<UUID, BigDecimal> balances = new HashMap<>();
        for (Path file : list(_folder))
        {
            try
            {
                balances.put(UUID.fromString(file.getFileName().toString().replace(EXTENSION, "")), read(file));
            }
            catch (IOException | InvalidConfigurationException | IllegalArgumentException e)
            {
                m_logger.log(Level.WARNING, "Could not copy the money of " + file, e);
            }
        }
        m_repository.save(balances);
        m_logger.log(Level.INFO, "Copied the pocket money of {0} players", balances.size());
    }

    private static List<Path> list(Path _folder)
    {
        try (Stream<Path> files = Files.list(_folder))
        {
            return files.filter(file -> file.toString().endsWith(EXTENSION)).toList();
        }
        catch (IOException e)
        {
            throw new IllegalStateException("Could not read the money in " + _folder, e);
        }
    }

    private static BigDecimal read(Path _file) throws IOException, InvalidConfigurationException
    {
        YamlConfiguration file = new YamlConfiguration();
        file.load(_file.toFile());
        return Purses.round(new BigDecimal(file.getString(MONEY, "0"))).max(BigDecimal.ZERO).min(Purses.MAXIMUM);
    }
}
