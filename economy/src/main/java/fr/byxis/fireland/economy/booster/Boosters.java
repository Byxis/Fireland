package fr.byxis.fireland.economy.booster;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.task.Background;
import fr.byxis.fireland.economy.token.Tokens;
import java.time.Instant;
import java.time.InstantSource;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.jetbrains.annotations.Nullable;

/**
 * The boosters of the server: one is active and the others wait in line. A booster of the same player and of the same
 * level as one of the line is placed right after it. Call every method on the main thread.
 */
public class Boosters
{
    private static final Comparator<Booster> ORDER = Comparator.comparing(Booster::isActive).reversed()
            .thenComparing(Booster::place).thenComparing(Booster::id);

    private final BoosterRepository m_repository;
    private final Background m_background;
    private final Tokens m_tokens;
    private final EventPublisher m_events;
    private final InstantSource m_clock;
    private final Logger m_logger;
    private final List<Booster> m_line = new ArrayList<>();
    private final Map<Long, Booster> m_unsaved = new HashMap<>();

    /**
     * Create the service.
     *
     * @param _repository reads and writes the boosters
     * @param _background runs what uses the database
     * @param _tokens     gives back the tokens of a cancelled booster
     * @param _events     announces the start and the end of a booster
     * @param _clock      the current time
     * @param _logger     where the failures are written
     */
    public Boosters(BoosterRepository _repository, Background _background, Tokens _tokens, EventPublisher _events,
            InstantSource _clock, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_tokens = _tokens;
        this.m_events = _events;
        this.m_clock = _clock;
        this.m_logger = _logger;
    }

    /**
     * Read the line again after a restart, and give back the tokens of the boosters that a crash prevented. This blocks, so
     * call it when the server starts, before the first player joins.
     */
    public void load()
    {
        m_line.clear();
        m_line.addAll(m_repository.findOpen());
        m_line.sort(ORDER);
        m_repository.findLostPayments().forEach(payment ->
        {
            m_logger.log(Level.WARNING, "The server crashed before this booster was stored, so it is refunded: {0}", payment);
            m_tokens.refund(payment.player(), payment.tokens(), payment.invoice());
        });
    }

    /**
     * End the active booster when its time is over, then start the next one. Call it every second.
     */
    public void tick()
    {
        Instant now = now();
        active().filter(booster -> !booster.endsAt().isAfter(now)).ifPresent(this::end);
        if (!m_line.isEmpty() && active().isEmpty())
        {
            Booster next = m_line.getFirst().started(now);
            m_line.set(0, next);
            save(next);
            m_events.publish(new BoosterStartedEvent(next));
        }
    }

    /**
     * Get the active booster.
     *
     * @return the booster, or empty if there is none
     */
    public Optional<Booster> active()
    {
        return m_line.stream().findFirst().filter(Booster::isActive);
    }

    /**
     * Get the boosters that wait.
     *
     * @return a copy of the line, the next one first
     */
    public List<Booster> waiting()
    {
        return m_line.stream().filter(booster -> !booster.isActive()).toList();
    }

    /**
     * Get the experience that the active booster adds.
     *
     * @return the bonus, in percent, zero without booster
     */
    public int experiencePercent()
    {
        return active().map(booster -> booster.level().experiencePercent()).orElse(0);
    }

    /**
     * Add a booster to the line. It starts at once if the line is empty. If it cannot be stored, the tokens are given
     * back.
     *
     * @param _buyer     who offers it
     * @param _level     what it brings
     * @param _hours     how long it lasts
     * @param _payment   the price and the invoice, or null if the staff creates it
     * @param _onAdded   receives the stored booster
     * @param _onFailure runs if the booster could not be stored
     */
    public void add(UUID _buyer, BoosterLevel _level, int _hours, @Nullable Booster.Payment _payment,
            Consumer<Booster> _onAdded, Runnable _onFailure)
    {
        Long follows = m_line.stream()
                .filter(booster -> booster.buyer().equals(_buyer) && booster.level().equals(_level))
                .map(Booster::place).findFirst().orElse(null);
        Booster booster = Booster.waiting(_buyer, _level, _hours, _payment, follows, now());
        m_background.run(() -> m_repository.insert(booster), stored ->
        {
            m_line.add(stored);
            m_line.sort(ORDER);
            tick();
            _onAdded.accept(stored);
        }, () ->
        {
            refund(booster);
            _onFailure.run();
        });
    }

    /**
     * Give up a booster that did not start. Its tokens are given back once this is stored, so a crash never leaves both.
     *
     * @param _buyer who asks, which must be the player who bought it
     * @param _id    the number of the booster
     * @return false if this player has no such booster in the line
     */
    public boolean cancel(UUID _buyer, long _id)
    {
        Optional<Booster> found = waiting().stream()
                .filter(booster -> booster.id() == _id && booster.buyer().equals(_buyer)).findFirst();
        found.ifPresent(booster ->
        {
            m_line.remove(booster);
            save(booster.withState(Booster.State.CANCELLED));
        });
        return found.isPresent();
    }

    /**
     * End the active booster now, without giving anything back.
     *
     * @return false if there is no active booster
     */
    public boolean stop()
    {
        Optional<Booster> active = active();
        active.ifPresent(booster ->
        {
            end(booster);
            tick();
        });
        return active.isPresent();
    }

    /**
     * Save again the changes that the database refused.
     */
    public void retrySaves()
    {
        List.copyOf(m_unsaved.values()).forEach(this::write);
    }

    /**
     * Count the changes that the database refused.
     *
     * @return the number of boosters that wait to be saved
     */
    public int countUnsaved()
    {
        return m_unsaved.size();
    }

    private void end(Booster _booster)
    {
        Booster ended = _booster.withState(Booster.State.ENDED);
        m_line.remove(_booster);
        save(ended);
        m_events.publish(new BoosterEndedEvent(ended));
    }

    private void refund(Booster _booster)
    {
        if (_booster.invoice() != null)
        {
            m_tokens.refund(_booster.buyer(), _booster.price(), _booster.invoice());
        }
    }

    private void save(Booster _booster)
    {
        m_unsaved.put(_booster.id(), _booster);
        write(_booster);
    }

    private void write(Booster _booster)
    {
        m_background.run(() -> m_repository.update(_booster), () ->
        {
            m_unsaved.remove(_booster.id(), _booster);
            if (_booster.state() == Booster.State.CANCELLED)
            {
                refund(_booster);
            }
        }, () -> m_logger.log(Level.SEVERE, "A booster is not saved yet: {0}", _booster));
    }

    private Instant now()
    {
        return m_clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }
}
