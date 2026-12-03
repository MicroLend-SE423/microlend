package pk.edu.giki.microlend.origination;

import java.time.LocalDate;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.products.Schedule;

/**
 * An approved loan, ready to be recorded: the amount and rate the decision allows, and the
 * schedule that repays it.
 *
 * @param id the new loan's identifier
 * @param borrower the customer
 * @param productCode the product
 * @param principal the approved amount, already capped by the risk grade (BR-10)
 * @param annualRateBp the loan's own annual rate in basis points: the product's base rate
 *     plus the grade's spread (BR-09)
 * @param grade the risk grade
 * @param disbursedOn the disbursement date
 * @param schedule the repayment schedule
 */
public record OpenedLoan(LoanId id, Borrower borrower, String productCode, Money principal,
                         int annualRateBp, RiskGrade grade, LocalDate disbursedOn,
                         Schedule schedule) {

    /**
     * Validates the loan, so a loan whose schedule does not repay it can never be recorded.
     *
     * @throws InvalidLoanApplicationException if a field is missing, the rate is negative, or
     *     the schedule's principal differs from the approved amount (BR-14)
     */
    public OpenedLoan {
        if (id == null || borrower == null || productCode == null || principal == null
            || grade == null || disbursedOn == null || schedule == null) {
            throw new InvalidLoanApplicationException("every field of an opened loan is required");
        }
        if (annualRateBp < 0) {
            throw new InvalidLoanApplicationException("rate may not be negative: " + annualRateBp);
        }
        if (schedule.totalPrincipal().compareTo(principal) != 0) {
            throw new InvalidLoanApplicationException("loan " + id + " lends "
                + principal.toPlainString() + " but its schedule repays "
                + schedule.totalPrincipal().toPlainString());
        }
    }
}
