package pk.edu.giki.microlend.ledger;

import java.time.Instant;
import java.util.List;

/**
 * The ledger lines of a write-off (BR-32, contract C-2, T-03).
 *
 * <p>A write-off is one balanced pair (BR-23): a {@link EntryType#WRITE_OFF} debit
 * moves the outstanding principal to the write-off account, and a
 * {@link EntryType#PRINCIPAL_WRITTEN_OFF} credit records that the borrower no
 * longer owes it. The end-of-day engine posts these lines, with
 * {@link LedgerWriter#appendAll}, in the same transaction as it saves the
 * written-off account.</p>
 */
public final class WriteOffPosting {

    private WriteOffPosting() {
    }

    /**
     * Builds the lines for a loan already written off.
     *
     * @param writtenOff the account returned by {@link LoanAccount#writeOff}
     * @param postedAt when the lines are posted
     * @return the debit then the credit, or no lines if nothing was outstanding
     * @throws InvalidLoanAccountException if an argument is null or the account is not
     *     written off
     */
    public static List<LedgerEntry> linesFor(final LoanAccount writtenOff, final Instant postedAt) {
        if (writtenOff == null || postedAt == null) {
            throw new InvalidLoanAccountException("a written-off account and a posting time are required");
        }
        if (writtenOff.status() != LoanStatus.WRITTEN_OFF) {
            throw new InvalidLoanAccountException("loan " + writtenOff.id() + " is "
                + writtenOff.status() + ", not written off");
        }
        if (writtenOff.outstandingPrincipal().isZero()) {
            return List.of();
        }
        return List.of(
            LedgerEntry.debit(writtenOff.id(), EntryType.WRITE_OFF,
                writtenOff.outstandingPrincipal(), postedAt),
            LedgerEntry.credit(writtenOff.id(), EntryType.PRINCIPAL_WRITTEN_OFF,
                writtenOff.outstandingPrincipal(), postedAt));
    }
}
