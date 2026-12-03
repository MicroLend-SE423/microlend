package pk.edu.giki.microlend.ledger;

import java.time.LocalDate;
import java.util.Optional;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;

/**
 * The ledger's view of one loan: its identity, lifecycle status and outstanding
 * principal.
 *
 * <p>The account defends its own consistency: an active loan has no closure
 * date, and a closed or written-off loan always has one. It also answers the
 * one question every posting path must ask first, whether the loan still
 * accepts money (BR-26). The account is immutable: applying an allocation
 * returns a new account. Closing on payoff is {@link #closeAsRepaid}, used by
 * {@link SettlementPolicy}; write-off belongs to the end-of-day engine.</p>
 */
public final class LoanAccount {

    private final LoanId id;
    private final LoanStatus status;
    private final Money outstandingPrincipal;
    private final LocalDate closedOn;

    private LoanAccount(final LoanId id, final LoanStatus status,
                        final Money outstandingPrincipal, final LocalDate closedOn) {
        this.id = id;
        this.status = status;
        this.outstandingPrincipal = outstandingPrincipal;
        this.closedOn = closedOn;
    }

    /**
     * Creates an active account, as at disbursement.
     *
     * @param id the loan identifier
     * @param outstandingPrincipal the principal still owed
     * @return the account
     * @throws InvalidLoanAccountException if either argument is null
     */
    public static LoanAccount active(final LoanId id, final Money outstandingPrincipal) {
        return restore(id, LoanStatus.ACTIVE, outstandingPrincipal, null);
    }

    /**
     * Rebuilds an account from stored state, for the repository.
     *
     * @param id the loan identifier
     * @param status the stored status
     * @param outstandingPrincipal the principal still owed
     * @param closedOn the closure or write-off date; null for an active loan
     * @return the account
     * @throws InvalidLoanAccountException if a required value is null, or the
     *     closure date does not match the status
     */
    public static LoanAccount restore(final LoanId id, final LoanStatus status,
                                      final Money outstandingPrincipal, final LocalDate closedOn) {
        requirePresent(id, "loan id is required");
        requirePresent(status, "status is required for loan " + id);
        requirePresent(outstandingPrincipal, "outstanding principal is required for loan " + id);
        requireClosureDateMatchesStatus(id, status, closedOn);
        return new LoanAccount(id, status, outstandingPrincipal, closedOn);
    }

    private static void requirePresent(final Object value, final String message) {
        if (value == null) {
            throw new InvalidLoanAccountException(message);
        }
    }

    /** An active loan has no closure date; a closed or written-off one must have one. */
    private static void requireClosureDateMatchesStatus(final LoanId id, final LoanStatus status,
                                                        final LocalDate closedOn) {
        final boolean active = status == LoanStatus.ACTIVE;
        if (active == (closedOn != null)) {
            throw new InvalidLoanAccountException(active
                ? "active loan " + id + " cannot have a closure date"
                : status + " loan " + id + " must have a closure date");
        }
    }

    /**
     * Refuses a payment if the loan no longer accepts money (BR-26).
     *
     * @throws LoanClosedException if the loan is closed or written off
     */
    public void ensureAcceptsPayment() {
        if (isClosed()) {
            throw new LoanClosedException(id, status, closedOn);
        }
    }

    /**
     * Applies an allocation to the account (BR-18).
     *
     * <p>Only the principal tier changes the account's state: penalty, fees
     * and interest are recorded by the ledger lines the posting path writes.
     * The account is immutable, so the result is a new account and this one is
     * left unchanged. A loan whose principal reaches zero stays
     * {@link LoanStatus#ACTIVE}; closing it is the settlement policy's
     * decision (L-06), not this method's.</p>
     *
     * @param allocation the split of one payment
     * @return the account after the allocation
     * @throws LoanClosedException if the loan is closed or written off (BR-26)
     * @throws InvalidAllocationException if the allocation is null, or its
     *     principal tier exceeds the outstanding principal
     */
    public LoanAccount applyAllocation(final Allocation allocation) {
        if (allocation == null) {
            throw new InvalidAllocationException("allocation is required for loan " + id);
        }
        ensureAcceptsPayment();
        if (allocation.toPrincipal().isGreaterThan(outstandingPrincipal)) {
            throw new InvalidAllocationException("allocation of "
                + allocation.toPrincipal().toPlainString() + " to principal exceeds the "
                + outstandingPrincipal.toPlainString() + " outstanding on loan " + id);
        }
        return new LoanAccount(id, status,
            outstandingPrincipal.minus(allocation.toPrincipal()), closedOn);
    }

    /**
     * Closes a loan whose principal has been repaid in full (BR-22).
     *
     * @param closedOn the business date of the payoff
     * @return a new, {@link LoanStatus#CLOSED} account; this one is unchanged
     * @throws LoanClosedException if the loan is already closed or written off
     * @throws InvalidLoanAccountException if the date is null or principal is still owed
     */
    public LoanAccount closeAsRepaid(final LocalDate closedOn) {
        ensureAcceptsPayment();
        if (closedOn == null) {
            throw new InvalidLoanAccountException("closure date is required for loan " + id);
        }
        if (!outstandingPrincipal.isZero()) {
            throw new InvalidLoanAccountException("loan " + id + " still owes "
                + outstandingPrincipal.toPlainString() + " principal and cannot be closed");
        }
        return new LoanAccount(id, LoanStatus.CLOSED, outstandingPrincipal, closedOn);
    }

    /**
     * Writes off a loan that is past recovery (BR-32, contract C-2).
     *
     * <p>The account keeps its outstanding principal as the amount written off;
     * moving it in the ledger is {@link WriteOffPosting}'s balanced pair. The new
     * account refuses payments (BR-26).</p>
     *
     * @param writtenOffOn the business date of the write-off
     * @return a new, {@link LoanStatus#WRITTEN_OFF} account; this one is unchanged
     * @throws LoanClosedException if the loan is already closed or written off
     * @throws InvalidLoanAccountException if the date is null
     */
    public LoanAccount writeOff(final LocalDate writtenOffOn) {
        ensureAcceptsPayment();
        if (writtenOffOn == null) {
            throw new InvalidLoanAccountException("write-off date is required for loan " + id);
        }
        return new LoanAccount(id, LoanStatus.WRITTEN_OFF, outstandingPrincipal, writtenOffOn);
    }

    /**
     * Reports whether the loan has stopped accepting payments, either because it
     * was repaid or because it was written off.
     *
     * @return true unless the status is {@link LoanStatus#ACTIVE}
     */
    public boolean isClosed() {
        return status != LoanStatus.ACTIVE;
    }

    /**
     * Returns the loan identifier.
     *
     * @return the identifier
     */
    public LoanId id() {
        return id;
    }

    /**
     * Returns the lifecycle status.
     *
     * @return the status
     */
    public LoanStatus status() {
        return status;
    }

    /**
     * Returns the principal still owed.
     *
     * @return the outstanding principal
     */
    public Money outstandingPrincipal() {
        return outstandingPrincipal;
    }

    /**
     * Returns the date the loan stopped accepting payments.
     *
     * @return the closure date, or empty for an active loan
     */
    public Optional<LocalDate> closedOn() {
        return Optional.ofNullable(closedOn);
    }
}
