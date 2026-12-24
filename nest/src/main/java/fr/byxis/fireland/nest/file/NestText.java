package fr.byxis.fireland.nest.file;

import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.FinePosition;
import io.papermc.paper.math.Position;
import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * The values that a file writes as a text: a position such as {@code 12 -6 40.5}, and a duration such as {@code 1h}. A
 * position stays on one line when the plugin writes the file, which keeps the changes easy to read.
 */
final class NestText
{
    private static final Pattern FINE = Pattern.compile("-?\\d{1,8}(\\.\\d+)?( -?\\d{1,8}(\\.\\d+)?){2}");
    private static final Pattern BLOCK = Pattern.compile("-?\\d{1,8}( -?\\d{1,8}){2}");
    private static final Pattern DURATION = Pattern.compile("(\\d{1,5})([smhd])");

    private NestText()
    {
    }

    static Optional<FinePosition> position(String _text)
    {
        if (!FINE.matcher(_text).matches())
        {
            return Optional.empty();
        }
        double[] axes = Arrays.stream(_text.split(" ")).mapToDouble(Double::parseDouble).toArray();
        return Optional.of(Position.fine(axes[0], axes[1], axes[2]));
    }

    /**
     * Write a position as {@link #position(String)} and {@link #block(String)} read it.
     *
     * @param _axes the three axes
     * @return the text, without a useless {@code .0}
     */
    static String format(double... _axes)
    {
        return Arrays.stream(_axes)
                .mapToObj(axis -> axis == Math.rint(axis) ? Long.toString((long) axis) : Double.toString(axis))
                .collect(Collectors.joining(" "));
    }

    static Optional<BlockPosition> block(String _text)
    {
        if (!BLOCK.matcher(_text).matches())
        {
            return Optional.empty();
        }
        int[] axes = Arrays.stream(_text.split(" ")).mapToInt(Integer::parseInt).toArray();
        return Optional.of(Position.block(axes[0], axes[1], axes[2]));
    }

    static Optional<Duration> duration(String _text)
    {
        Matcher matcher = DURATION.matcher(_text);
        if (!matcher.matches())
        {
            return Optional.empty();
        }
        long amount = Long.parseLong(matcher.group(1));
        return Optional.of(switch (matcher.group(2))
        {
            case "s" -> Duration.ofSeconds(amount);
            case "m" -> Duration.ofMinutes(amount);
            case "h" -> Duration.ofHours(amount);
            default -> Duration.ofDays(amount);
        });
    }
}
