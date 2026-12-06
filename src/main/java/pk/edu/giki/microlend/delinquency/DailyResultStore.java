package pk.edu.giki.microlend.delinquency;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LoanAccount;

/**
 * The storage the end-of-day engine needs, declared here and implemented in
 * {@code persistence} (dependency inversion, M1 section 4.5).
 */
public interface DailyResultStore {

    /**
     * The loans the end-of-day run must process.
     *
     * @return the ids of every active loan
     */
    List<LoanId> activeLoans();

    /**
     * The loan's latest recorded result. Its date tells the engine from which day penalty
     * is still owed (BR-27) and whether a date has already been processed; its
     * classification is compared with today's to detect a change (BR-34).
     *
     * @param loanId the loan
     * @return the latest snapshot, or empty for a loan never processed
     */
    Optional<DailySnapshot> lastSnapshot(LoanId loanId);

    /**
     * The loan's account as stored now, read to write it off (BR-32).
     *
     * @param loanId the loan
     * @return the account
     */
    LoanAccount account(LoanId loanId);

    /**
     * Records one loan's result for one business date: the snapshot, the day's ledger
     * lines and, for a write-off, the written-off account, all or nothing. A date already
     * recorded for the loan is left untouched, which makes the end-of-day run idempotent
     * (BR-33). A loan that is no longer active, because it closed after
     * {@link #activeLoans} listed it, is left untouched too (DEF-049). A write-off of a loan
     * that changed since {@link #account} read it is refused, and nothing is recorded.
     *
     * @param loanId the loan
     * @param businessDate the date processed
     * @param daysPastDue days past due on that date
     * @param classification the classification on that date
     * @param lines the balanced penalty and write-off lines, empty when there are none
     * @param writeOff the account written off on this date, or empty
     * @return true if recorded now, false if the date was already recorded or the loan is
     *     no longer active
     */
    boolean record(LoanId loanId, LocalDate businessDate, int daysPastDue,
                   Classification classification, List<LedgerEntry> lines,
                   Optional<LoanAccount> writeOff);

    /**
     * Records a day with no write-off; see the six-argument {@code record}.
     *
     * @param loanId the loan
     * @param businessDate the date processed
     * @param daysPastDue days past due on that date
     * @param classification the classification on that date
     * @param accruals the balanced penalty lines, empty when no penalty accrued
     * @return true if recorded now, false if the date was already recorded or the loan is
     *     no longer active
     */
    default boolean record(LoanId loanId, LocalDate businessDate, int daysPastDue,
                           Classification classification, List<LedgerEntry> accruals) {
        return record(loanId, businessDate, daysPastDue, classification, accruals,
            Optional.empty());
    }
}
