package pk.edu.giki.microlend;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.InstalmentDue;
import pk.edu.giki.microlend.ledger.InstalmentsDueSource;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LedgerReader;
import pk.edu.giki.microlend.products.Instalment;
import pk.edu.giki.microlend.products.Schedule;
import pk.edu.giki.microlend.products.ScheduleNotFoundException;
import pk.edu.giki.microlend.products.ScheduleRepository;

/**
 * Supplies the ledger's {@link InstalmentsDueSource} role from the saved schedule (decision
 * D-02, BR-19, BR-20, FR-13, FR-14).
 *
 * <p>It lists only the instalments with {@code dueDate <= businessDate}, oldest first, so a
 * payment larger than what is due becomes advance credit (BR-21) and interest that is not yet
 * earned is never charged. Each {@link Instalment} is reduced by the ledger's net
 * {@link EntryType#INTEREST_REPAYMENT} and {@link EntryType#PRINCIPAL_REPAYMENT} totals, applied
 * oldest first per decision D-01 (DEF-024, T-01), and instalments already paid in full are
 * omitted; fees are always zero (BR-18).</p>
 *
 * <p>It sits in the root package, next to {@link CompositionRoot}, because it reads
 * {@code products} and {@code ledger} types; putting it in either module would create a cycle
 * or invert the dependency direction (D-02).</p>
 *
 * <p><b>Penalty.</b> It comes from a {@link PenaltyLookup} given at construction, so the
 * delinquency side can plug the accrued penalty in without editing this class. Without one, the
 * penalty is zero.</p>
 */
public final class ScheduleInstalmentsDueSource implements InstalmentsDueSource {

    /**
     * Role that says how much penalty is accrued and unpaid on one instalment. Supplied by the
     * delinquency side; declared here so this class depends on no other module's types.
     */
    @FunctionalInterface
    public interface PenaltyLookup {

        /** A lookup that always answers zero: no penalty known. */
        PenaltyLookup NONE = (loanId, sequence, businessDate) -> Money.ZERO;

        /**
         * Returns the penalty accrued and unpaid on one instalment.
         *
         * @param loanId the loan
         * @param sequence the instalment's position in the schedule, from 1
         * @param businessDate the business date of the call
         * @return the penalty, never null
         */
        Money penaltyFor(LoanId loanId, int sequence, LocalDate businessDate);
    }

    private final ScheduleRepository schedules;
    private final PenaltyLookup penalties;
    private final LedgerReader ledger;

    /**
     * Creates a source that reports no penalty and reads no paid-to-date totals.
     *
     * @param schedules where a loan's schedule is read
     * @throws NullPointerException if the argument is null
     */
    public ScheduleInstalmentsDueSource(final ScheduleRepository schedules) {
        this(schedules, PenaltyLookup.NONE, loanId -> List.of());
    }

    /**
     * Creates a source with a penalty lookup and no ledger paid-to-date reader.
     *
     * @param schedules where a loan's schedule is read
     * @param penalties how much penalty is accrued on each instalment
     * @throws NullPointerException if an argument is null
     */
    public ScheduleInstalmentsDueSource(final ScheduleRepository schedules,
                                        final PenaltyLookup penalties) {
        this(schedules, penalties, loanId -> List.of());
    }

    /**
     * Creates a source that deducts paid-to-date totals from the ledger and reports no penalty
     * directly (paired with {@link PenaltyOwingInstalmentsDueSource}).
     *
     * @param schedules where a loan's schedule is read
     * @param ledger read-only ledger view for paid-to-date totals
     * @throws NullPointerException if an argument is null
     */
    public ScheduleInstalmentsDueSource(final ScheduleRepository schedules,
                                        final LedgerReader ledger) {
        this(schedules, PenaltyLookup.NONE, ledger);
    }

    /**
     * Creates a source with both a penalty lookup and a ledger reader for paid-to-date totals.
     *
     * @param schedules where a loan's schedule is read
     * @param penalties how much penalty is accrued on each instalment
     * @param ledger read-only ledger view for paid-to-date totals
     * @throws NullPointerException if an argument is null
     */
    public ScheduleInstalmentsDueSource(final ScheduleRepository schedules,
                                        final PenaltyLookup penalties,
                                        final LedgerReader ledger) {
        this.schedules = Objects.requireNonNull(schedules, "schedule repository is required");
        this.penalties = Objects.requireNonNull(penalties, "penalty lookup is required");
        this.ledger = Objects.requireNonNull(ledger, "ledger reader is required");
    }

    /**
     * Returns the instalments due on or before the business date that still owe money, oldest
     * first, net of ledger repayments applied oldest first (D-01, DEF-024).
     *
     * @param loanId the loan
     * @param businessDate the business date of the posting
     * @return an unmodifiable list; empty when nothing is owed
     * @throws NullPointerException if an argument is null
     * @throws ScheduleNotFoundException if the loan has no saved schedule
     */
    @Override
    public List<InstalmentDue> owing(final LoanId loanId, final LocalDate businessDate) {
        Objects.requireNonNull(loanId, "loan id is required");
        Objects.requireNonNull(businessDate, "business date is required");
        final Schedule schedule = schedules.scheduleFor(loanId)
            .orElseThrow(() -> new ScheduleNotFoundException(loanId, "schedule"));
        final List<LedgerEntry> entries = ledger.entriesFor(loanId);
        Money interestPaid = netPaid(entries, EntryType.INTEREST_REPAYMENT);
        Money principalPaid = netPaid(entries, EntryType.PRINCIPAL_REPAYMENT);
        final List<Instalment> instalments = schedule.instalments();
        final Money[] interestOwed = new Money[instalments.size()];
        final Money[] principalOwed = new Money[instalments.size()];
        for (int i = 0; i < instalments.size(); i++) {
            final Instalment instalment = instalments.get(i);
            final Money interestCover = min(interestPaid, instalment.interest());
            interestPaid = interestPaid.minus(interestCover);
            interestOwed[i] = instalment.interest().minus(interestCover);

            final Money principalCover = min(principalPaid, instalment.principal());
            principalPaid = principalPaid.minus(principalCover);
            principalOwed[i] = instalment.principal().minus(principalCover);
        }
        // DEF-053, BR-21: credit held from an overpayment settles what is still owed, oldest
        // first, interest before principal, after the interest and principal totals.
        Money advance = netPaid(entries, EntryType.ADVANCE_CREDIT);
        for (int i = 0; i < instalments.size(); i++) {
            final Money interestCover = min(advance, interestOwed[i]);
            advance = advance.minus(interestCover);
            interestOwed[i] = interestOwed[i].minus(interestCover);

            final Money principalCover = min(advance, principalOwed[i]);
            advance = advance.minus(principalCover);
            principalOwed[i] = principalOwed[i].minus(principalCover);
        }
        final List<InstalmentDue> due = new ArrayList<>();
        for (int i = 0; i < instalments.size(); i++) {
            final Instalment instalment = instalments.get(i);
            if (!instalment.dueDate().isAfter(businessDate)) {
                final Money penalty = penalties.penaltyFor(loanId, instalment.sequence(), businessDate);
                if (!penalty.isZero() || !interestOwed[i].isZero() || !principalOwed[i].isZero()) {
                    due.add(new InstalmentDue(instalment.sequence(), instalment.dueDate(),
                        penalty, Money.ZERO, interestOwed[i], principalOwed[i]));
                }
            }
        }
        return List.copyOf(due);
    }

    private static Money netPaid(final List<LedgerEntry> entries, final EntryType target) {
        Money paid = Money.ZERO;
        Money reversed = Money.ZERO;
        for (final LedgerEntry entry : entries) {
            final boolean isReversal = entry.isReversal();
            final EntryType effective = isReversal
                ? entry.reverses().map(LedgerEntry::type).orElse(EntryType.REVERSAL)
                : entry.type();
            if (effective == target) {
                if (isReversal) {
                    reversed = reversed.plus(entry.amount());
                } else {
                    paid = paid.plus(entry.amount());
                }
            }
        }
        return paid.isGreaterThan(reversed) ? paid.minus(reversed) : Money.ZERO;
    }

    private static Money min(final Money available, final Money required) {
        return available.isGreaterThan(required) ? required : available;
    }
}
