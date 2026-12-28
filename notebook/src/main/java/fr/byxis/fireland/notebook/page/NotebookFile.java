package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.notebook.player.Fact;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;

/**
 * Reads the pages of {@code notebook.yml}. A mistake stops the start of the server.
 */
public final class NotebookFile
{
    private static final String FILE = "notebook.yml";
    private static final String GUIDE = "guide";
    private static final String CREATURES = "creatures";
    private static final String NESTS = "nests";
    private static final String PLACES = "places";
    private static final String CREATURE = "creature";
    private static final String THRESHOLDS = "thresholds";
    private static final String REGION = "region";
    private static final String NOTES = "notes";
    private static final String NEST = "nest";
    private static final String SKETCH = "sketch";
    private static final String NAME = "[a-z0-9-]+";
    private static final Map<String, Fact.Kind> TRIGGERS = Map.of("effects", Fact.Kind.EFFECT, "blocks", Fact.Kind.BLOCK,
            CREATURES, Fact.Kind.CREATURE, "regions", Fact.Kind.REGION, "worlds", Fact.Kind.WORLD, "deeds", Fact.Kind.DEED);
    private static final Set<String> DEEDS = Arrays.stream(Deed.values()).map(deed -> Fact.of(deed).name())
            .collect(Collectors.toSet());

    private NotebookFile()
    {
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the pages
     * @throws IllegalStateException if a value is wrong
     */
    public static Pages load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(GUIDE, CREATURES, NESTS, PLACES);
        List<Page> pages = new ArrayList<>();
        Set<String> names = new HashSet<>();
        addAll(pages, names, file.section(GUIDE), NotebookFile::readGuide);
        addAll(pages, names, file.section(CREATURES), NotebookFile::readCreature);
        addAll(pages, names, file.section(NESTS), NotebookFile::readNest);
        addAll(pages, names, file.section(PLACES), NotebookFile::readPlace);
        return new Pages(pages);
    }

    private static void addAll(List<Page> _pages, Set<String> _names, FileSection _part, Function<Named, Page> _reader)
    {
        for (String name : _part.keys())
        {
            _part.check(name.matches(NAME), name, "must have small letters, digits and dashes only");
            _part.check(_names.add(name), name, "is the name of another page");
            _pages.add(_reader.apply(new Named(name, _part.section(name))));
        }
    }

    private static GuidePage readGuide(Named _page)
    {
        FileSection values = _page.values();
        values.check(!values.keys().isEmpty(), "line", "must be there, a page has one line at least");
        return new GuidePage(_page.name(), values.keys().stream().map(line -> readLine(values.section(line))).toList());
    }

    private static Set<Fact> readLine(FileSection _line)
    {
        _line.allowOnly(TRIGGERS.keySet().toArray(String[]::new));
        Set<Fact> facts = _line.keys().stream()
                .flatMap(key -> _line.texts(key).stream().map(name -> readTrigger(_line, key, name)))
                .collect(Collectors.toSet());
        if (facts.isEmpty())
        {
            throw _line.error(String.join(" or ", TRIGGERS.keySet().stream().sorted().toList()),
                    "must say what writes the line");
        }
        return facts;
    }

    private static Fact readTrigger(FileSection _values, String _key, String _name)
    {
        Fact.Kind kind = TRIGGERS.get(_key);
        boolean exists = switch (kind)
        {
            case EFFECT -> Registry.MOB_EFFECT.get(NamespacedKey.minecraft(_name)) != null;
            case DEED -> DEEDS.contains(_name);
            case BLOCK -> Optional.ofNullable(Material.getMaterial(_name)).filter(Material::isBlock).isPresent();
            default -> true;
        };
        _values.check(exists, _key, "has the unknown value " + _name);
        return new Fact(kind, _name);
    }

    private static CreaturePage readCreature(Named _page)
    {
        FileSection values = _page.values();
        values.allowOnly(CREATURE, THRESHOLDS, NEST, SKETCH);
        List<Integer> thresholds = values.numbers(THRESHOLDS);
        values.check(thresholds.getFirst() >= 1 && thresholds.stream().sorted().distinct().toList().equals(thresholds),
                THRESHOLDS, "must go up, from 1 at least");
        return new CreaturePage(_page.name(), values.requiredText(CREATURE), thresholds, values.text(NEST), readSketch(values));
    }

    private static NestPage readNest(Named _page)
    {
        FileSection values = _page.values();
        values.allowOnly(NEST, SKETCH);
        return new NestPage(_page.name(), values.requiredText(NEST), readSketch(values));
    }

    private static PlacePage readPlace(Named _page)
    {
        FileSection values = _page.values();
        values.allowOnly(REGION, NOTES, NEST, SKETCH);
        List<String> notes = values.keys().contains(NOTES) ? values.texts(NOTES) : List.of();
        values.check(notes.stream().allMatch(note -> note.matches(NAME)), NOTES,
                "must have small letters, digits and dashes only, like the names of the notes");
        values.check(notes.stream().distinct().count() == notes.size(), NOTES, "has the same note twice");
        return new PlacePage(_page.name(), values.requiredText(REGION), notes, values.text(NEST), readSketch(values));
    }

    private static Optional<String> readSketch(FileSection _values)
    {
        Optional<String> sketch = _values.text(SKETCH);
        _values.check(sketch.isEmpty() || sketch.get().matches(NAME), SKETCH, "must have small letters, digits and dashes only");
        return sketch;
    }

    private record Named(String name, FileSection values)
    {
    }
}
