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

/**
 * Adds the penalty accrued at end of day and not yet paid to what a loan owes, so the
 * allocation waterfall clears it before fees, interest and principal (BR-18, FR-13).
 *
 * <p>A Decorator over another {@link InstalmentsDueSource}: the instalments come from the
 * wrapped source unchanged, and the loan's unpaid penalty is put on the first of them, the
 * oldest: {@link ScheduleInstalmentsDueSource} lists instalments in due-date order. Penalty is
 * accrued per loan, not per instalment (BR-27), so the oldest instalment is where the waterfall
 * meets it first. The unpaid amount is read from the ledger: penalty accruals less penalty
 * repayments, each net of its reversals (BR-24).</p>
 *
 * <p>When the wrapped source lists nothing, the penalty is not offered. Since paid-to-date
 * (DEF-024, T-01) the source drops instalments that are paid in full, so this happens only
 * when nothing that has fallen due is still owed. The waterfall pays penalty first (BR-18), so
 * interest and principal are cleared only after the penalty owed at that time; penalty accrues
 * only on an instalment still owed, so none is left without an instalment to carry it.</p>
 */
public final class PenaltyOwingInstalmentsDueSource implements InstalmentsDueSource {

    private final InstalmentsDueSource wrapped;
    private final LedgerReader ledger;

    /**
     * Wraps a source of instalments.
     *
     * @param wrapped what each loan owes, without penalty
     * @param ledger where accrued and repaid penalty is read
     * @throws NullPointerException if an argument is null
     */
    public PenaltyOwingInstalmentsDueSource(final InstalmentsDueSource wrapped,
                                           final LedgerReader ledger) {
        this.wrapped = Objects.requireNonNull(wrapped, "wrapped source is required");
        this.ledger = Objects.requireNonNull(ledger, "ledger is required");
    }

    @Override
    public List<InstalmentDue> owing(final LoanId loanId, final LocalDate businessDate) {
        final List<InstalmentDue> owing = wrapped.owing(loanId, businessDate);
        final Money penalty = unpaidPenalty(ledger.entriesFor(loanId));
        if (owing.isEmpty() || penalty.isZero()) {
            return owing;
        }
        final List<InstalmentDue> withPenalty = new ArrayList<>(owing);
        final InstalmentDue oldest = owing.get(0);
        withPenalty.set(0, new InstalmentDue(oldest.sequence(), oldest.dueDate(),
            oldest.penalty().plus(penalty), oldest.fees(), oldest.interest(), oldest.principal()));
        return List.copyOf(withPenalty);
    }

    private static Money unpaidPenalty(final List<LedgerEntry> lines) {
        Money accrued = Money.ZERO;
        Money repaid = Money.ZERO;
        for (final LedgerEntry line : lines) {
            final boolean reversal = line.isReversal();
            final EntryType type = reversal
                ? line.reverses().map(LedgerEntry::type).orElse(EntryType.REVERSAL)
                : line.type();
            if (type == EntryType.PENALTY_ACCRUAL) {
                accrued = reversal ? accrued.minus(line.amount()) : accrued.plus(line.amount());
            } else if (type == EntryType.PENALTY_REPAYMENT) {
                repaid = reversal ? repaid.minus(line.amount()) : repaid.plus(line.amount());
            }
        }
        return accrued.isGreaterThan(repaid) ? accrued.minus(repaid) : Money.ZERO;
    }
}
