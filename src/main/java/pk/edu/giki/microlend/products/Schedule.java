package pk.edu.giki.microlend.products;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import pk.edu.giki.microlend.common.Money;

/**
 * The repayment schedule of one loan: its instalments in order, and optionally the disbursement
 * date that begins the first interest period (BR-13, BR-22).
 *
 * <p>Immutable. {@link #instalments()} returns an unmodifiable list, so no caller can change
 * what a loan owes by editing the list it was handed.</p>
 */
public final class Schedule {

    private final List<Instalment> instalments;
    private final LocalDate disbursedOn;

    /**
     * Creates a schedule without an explicit disbursement date.
     *
     * @param instalments the instalments in order; copied, so later changes to the argument do
     *     not affect the schedule
     * @throws InvalidScheduleException if the list is null, empty, or holds a null element
     */
    public Schedule(final List<Instalment> instalments) {
        this(instalments, null);
    }

    /**
     * Creates a schedule with its disbursement date.
     *
     * @param instalments the instalments in order; copied, so later changes to the argument do
     *     not affect the schedule
     * @param disbursedOn the disbursement date, or null if not recorded
     * @throws InvalidScheduleException if the list is null, empty, or holds a null element
     */
    public Schedule(final List<Instalment> instalments, final LocalDate disbursedOn) {
        if (instalments == null || instalments.isEmpty()) {
            throw new InvalidScheduleException("a schedule needs at least one instalment");
        }
        for (Instalment instalment : instalments) {
            if (instalment == null) {
                throw new InvalidScheduleException("a schedule cannot hold a missing instalment");
            }
        }
        this.instalments = List.copyOf(instalments);
        this.disbursedOn = disbursedOn;
    }

    /**
     * Returns the instalments in order.
     *
     * @return an unmodifiable list
     */
    public List<Instalment> instalments() {
        return instalments;
    }

    /**
     * Returns the disbursement date that begins the first interest period, if recorded.
     *
     * @return the disbursement date, or empty when constructed without one
     */
    public Optional<LocalDate> disbursedOn() {
        return Optional.ofNullable(disbursedOn);
    }

    /**
     * Returns the principal the instalments add up to.
     *
     * @return the sum of principal over all instalments
     */
    public Money totalPrincipal() {
        Money sum = Money.ZERO;
        for (Instalment instalment : instalments) {
            sum = sum.plus(instalment.principal());
        }
        return sum;
    }

    /**
     * Returns the interest the instalments add up to.
     *
     * @return the sum of interest over all instalments
     */
    public Money totalInterest() {
        Money sum = Money.ZERO;
        for (Instalment instalment : instalments) {
            sum = sum.plus(instalment.interest());
        }
        return sum;
    }

    /**
     * Returns everything the borrower pays over the life of the loan.
     *
     * @return total principal plus total interest
     */
    public Money totalPayable() {
        return totalPrincipal().plus(totalInterest());
    }
}
