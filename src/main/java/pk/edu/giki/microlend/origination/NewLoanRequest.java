package pk.edu.giki.microlend.origination;

import java.time.LocalDate;
import pk.edu.giki.microlend.common.Money;

/**
 * A request to open a loan: who is borrowing, on which product, how much and for how long.
 *
 * <p>Only the shape of the request is checked here. Whether the borrower qualifies, and for
 * how much, is the eligibility evaluator's decision (BR-01 to BR-10).</p>
 *
 * @param borrower the customer
 * @param productCode the product applied for
 * @param requestedAmount the amount asked for
 * @param tenureMonths the number of monthly instalments asked for
 * @param graceMonths months before the first instalment falls due, 0 or more (BR-13)
 * @param disbursementDate the date the loan is paid out
 */
public record NewLoanRequest(Borrower borrower, String productCode, Money requestedAmount,
                             int tenureMonths, int graceMonths, LocalDate disbursementDate) {

    /**
     * Validates the request at the system boundary.
     *
     * @throws InvalidLoanApplicationException if a field is missing, the product code is
     *     blank, or the grace period is negative
     */
    public NewLoanRequest {
        if (borrower == null || requestedAmount == null || disbursementDate == null) {
            throw new InvalidLoanApplicationException(
                "borrower, requested amount and disbursement date are required");
        }
        if (productCode == null || productCode.isBlank()) {
            throw new InvalidLoanApplicationException("product code is required");
        }
        if (graceMonths < 0) {
            throw new InvalidLoanApplicationException(
                "grace period may not be negative: " + graceMonths);
        }
        productCode = productCode.trim();
    }
}
