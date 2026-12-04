package pk.edu.giki.microlend.reporting;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.products.Instalment;

/**
 * Read-only snapshot of a loan's origination terms and schedule used by
 * {@link PortfolioReporter} (FR-29, FR-30).
 *
 * @param loanId the loan identifier
 * @param disbursedOn the disbursement date
 * @param principal the original disbursed principal
 * @param instalments the loan's scheduled instalments in sequence order
 */
public record PortfolioLoan(LoanId loanId, LocalDate disbursedOn, Money principal,
                            List<Instalment> instalments) {

    /**
     * Validates and copies the loan snapshot.
     *
     * @throws NullPointerException if any argument or instalment element is null
     */
    public PortfolioLoan {
        Objects.requireNonNull(loanId, "loan id is required");
        Objects.requireNonNull(disbursedOn, "disbursement date is required");
        Objects.requireNonNull(principal, "principal is required");
        instalments = List.copyOf(Objects.requireNonNull(instalments, "instalments are required"));
    }
}
