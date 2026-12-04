package pk.edu.giki.microlend.reporting;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LedgerReader;

/**
 * Renders the customer statement of a loan for a date range (BR-35, FR-28, TC-REP-01).
 *
 * <p>It reads only through {@link LedgerReader}, the read-only role (M1 section 4.4, interface
 * segregation), so a report can never write to the ledger.</p>
 *
 * <p><b>Reading of "running balance" (DEF-028, CAPA-011).</b> Every real ledger posting is a
 * balanced pair (BR-23) with a customer-facing leg and an internal counterpart leg (for example
 * {@code PAYMENT_RECEIVED} against the repayment tier credits, or {@code PENALTY_INCOME}
 * against {@code PENALTY_ACCRUAL}). Every entry in the inclusive date range is listed, while
 * the running balance (debits less credits on the larger side, {@link Balance}) sums only
 * customer-facing entries and their reversals. Entries before the range make up the opening
 * balance, and an entry's day is its posting instant in the renderer's time zone.</p>
 */
public final class StatementRenderer {

    private static final Set<EntryType> CUSTOMER_FACING = EnumSet.of(
        EntryType.PRINCIPAL_DISBURSEMENT,
        EntryType.PENALTY_ACCRUAL,
        EntryType.PENALTY_REPAYMENT,
        EntryType.FEE_REPAYMENT,
        EntryType.INTEREST_REPAYMENT,
        EntryType.PRINCIPAL_REPAYMENT,
        EntryType.ADVANCE_CREDIT,
        EntryType.REBATE_REFUND_DUE,
        EntryType.PRINCIPAL_WRITTEN_OFF);

    private final LedgerReader ledger;
    private final ZoneId zone;

    /**
     * Creates a renderer.
     *
     * @param ledger the read-only view of the ledger
     * @param zone the time zone that turns a posting instant into a business day
     * @throws NullPointerException if an argument is null
     */
    public StatementRenderer(final LedgerReader ledger, final ZoneId zone) {
        this.ledger = Objects.requireNonNull(ledger, "ledger reader is required");
        this.zone = Objects.requireNonNull(zone, "time zone is required");
    }

    /**
     * Renders the statement of one loan.
     *
     * @param loanId the loan
     * @param from the first day, inclusive
     * @param to the last day, inclusive
     * @return the statement; empty of lines, with the opening balance, when nothing was posted in
     *     the range
     * @throws NullPointerException if an argument is null
     * @throws InvalidStatementRangeException if {@code from} is after {@code to}
     */
    public Statement render(final LoanId loanId, final LocalDate from, final LocalDate to) {
        Objects.requireNonNull(loanId, "loan id is required");
        Objects.requireNonNull(from, "start date is required");
        Objects.requireNonNull(to, "end date is required");
        if (from.isAfter(to)) {
            throw new InvalidStatementRangeException(from, to);
        }
        final List<LedgerEntry> entries = ledger.entriesFor(loanId);
        Money debits = Money.ZERO;
        Money credits = Money.ZERO;
        for (LedgerEntry entry : entries) {
            if (dayOf(entry).isBefore(from) && isCustomerFacing(entry)) {
                debits = debits.plus(entry.debit());
                credits = credits.plus(entry.credit());
            }
        }
        final Balance opening = Balance.of(debits, credits);
        final List<StatementLine> lines = new ArrayList<>();
        for (LedgerEntry entry : entries) {
            final LocalDate day = dayOf(entry);
            if (!day.isBefore(from) && !day.isAfter(to)) {
                if (isCustomerFacing(entry)) {
                    debits = debits.plus(entry.debit());
                    credits = credits.plus(entry.credit());
                }
                lines.add(new StatementLine(entry, Balance.of(debits, credits)));
            }
        }
        final Balance closing = Balance.of(debits, credits);
        return new Statement(loanId, from, to, opening, lines, closing);
    }

    private LocalDate dayOf(final LedgerEntry entry) {
        return entry.postedAt().atZone(zone).toLocalDate();
    }

    private static boolean isCustomerFacing(final LedgerEntry entry) {
        if (entry.isReversal()) {
            return entry.reverses().map(StatementRenderer::isCustomerFacing).orElse(false);
        }
        return CUSTOMER_FACING.contains(entry.type());
    }
}
