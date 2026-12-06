package pk.edu.giki.microlend.delinquency;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicInteger;
import pk.edu.giki.microlend.common.LockRegistry;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LoanAccount;

/**
 * Test double for {@link DailyResultStore}. It keeps one snapshot per loan and date,
 * like the SQLite unique key, and counts every call made without the loan's lock held.
 * Every loan is active with {@link #OUTSTANDING} outstanding until it is written off.
 */
final class InMemoryDailyResultStore implements DailyResultStore {

    static final Money OUTSTANDING = Money.of(new BigDecimal("10000.00"));

    private final List<LoanId> active;
    private final LockRegistry locks;
    private final Map<LoanId, ConcurrentSkipListMap<LocalDate, Classification>> snapshots =
        new ConcurrentHashMap<>();
    private final List<LedgerEntry> ledger = Collections.synchronizedList(new ArrayList<>());
    private final AtomicInteger unlockedCalls = new AtomicInteger();
    private final Map<LoanId, LoanAccount> writtenOff = new ConcurrentHashMap<>();

    InMemoryDailyResultStore(final List<LoanId> active, final LockRegistry locks) {
        this.active = List.copyOf(active);
        this.locks = locks;
    }

    void seed(final LoanId loanId, final LocalDate date, final Classification classification) {
        snapshots.computeIfAbsent(loanId, id -> new ConcurrentSkipListMap<>())
            .put(date, classification);
    }

    @Override
    public List<LoanId> activeLoans() {
        return active;
    }

    @Override
    public Optional<DailySnapshot> lastSnapshot(final LoanId loanId) {
        checkLocked(loanId);
        final ConcurrentSkipListMap<LocalDate, Classification> history = snapshots.get(loanId);
        if (history == null || history.isEmpty()) {
            return Optional.empty();
        }
        final Map.Entry<LocalDate, Classification> last = history.lastEntry();
        return Optional.of(new DailySnapshot(last.getKey(), last.getValue()));
    }

    @Override
    public LoanAccount account(final LoanId loanId) {
        checkLocked(loanId);
        return LoanAccount.active(loanId, OUTSTANDING);
    }

    @Override
    public boolean record(final LoanId loanId, final LocalDate businessDate,
                          final int daysPastDue, final Classification classification,
                          final List<LedgerEntry> lines, final Optional<LoanAccount> writeOff) {
        checkLocked(loanId);
        final boolean first = snapshots.computeIfAbsent(loanId, id -> new ConcurrentSkipListMap<>())
            .putIfAbsent(businessDate, classification) == null;
        if (first) {
            ledger.addAll(lines);
            writeOff.ifPresent(account -> writtenOff.put(loanId, account));
        }
        return first;
    }

    Optional<LoanAccount> writtenOff(final LoanId loanId) {
        return Optional.ofNullable(writtenOff.get(loanId));
    }

    void checkLocked(final LoanId loanId) {
        if (!locks.lockFor(loanId).isHeldByCurrentThread()) {
            unlockedCalls.incrementAndGet();
        }
    }

    int snapshotCount() {
        return snapshots.values().stream().mapToInt(Map::size).sum();
    }

    List<LedgerEntry> ledger() {
        synchronized (ledger) {
            return List.copyOf(ledger);
        }
    }

    int unlockedCalls() {
        return unlockedCalls.get();
    }
}
