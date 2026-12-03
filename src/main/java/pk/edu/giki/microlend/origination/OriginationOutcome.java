package pk.edu.giki.microlend.origination;

import java.util.Objects;
import java.util.Optional;

/**
 * The result of an application: the opened loan, or the reason it was rejected (BR-08).
 */
public final class OriginationOutcome {

    private final OpenedLoan loan;
    private final Decision decision;

    private OriginationOutcome(final OpenedLoan loan, final Decision decision) {
        this.loan = loan;
        this.decision = decision;
    }

    /**
     * Returns an approval.
     *
     * @param loan the loan that was opened
     * @param decision the approving decision
     * @return the outcome
     */
    static OriginationOutcome approved(final OpenedLoan loan, final Decision decision) {
        return new OriginationOutcome(Objects.requireNonNull(loan, "loan is required"), decision);
    }

    /**
     * Returns a rejection.
     *
     * @param decision the rejecting decision
     * @return the outcome
     */
    static OriginationOutcome rejected(final Decision decision) {
        return new OriginationOutcome(null, decision);
    }

    /**
     * Reports whether a loan was opened.
     *
     * @return true if approved
     */
    public boolean isApproved() {
        return loan != null;
    }

    /**
     * Returns the loan that was opened.
     *
     * @return the loan, or empty if the application was rejected
     */
    public Optional<OpenedLoan> loan() {
        return Optional.ofNullable(loan);
    }

    /**
     * Returns why the application was rejected.
     *
     * @return the first rule that failed, or empty if approved
     */
    public Optional<RejectionReason> reason() {
        return decision.reason();
    }
}
