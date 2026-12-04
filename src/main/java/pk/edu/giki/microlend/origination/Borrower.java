package pk.edu.giki.microlend.origination;

import java.time.LocalDate;
import pk.edu.giki.microlend.common.Money;

/**
 * The customer a loan is opened for, as entered at the new-loan screen.
 *
 * @param customerId the customer's identifier, for example a CNIC number; not blank
 * @param fullName the customer's name; not blank
 * @param dateOfBirth the date of birth, for the age rules (BR-01, BR-02)
 * @param monthlyIncome declared monthly income, for the burden ratio (BR-04)
 */
public record Borrower(String customerId, String fullName, LocalDate dateOfBirth,
                       Money monthlyIncome) {

    /**
     * Validates the borrower at the system boundary.
     *
     * @throws InvalidLoanApplicationException if a field is missing or a text field is blank
     */
    public Borrower {
        if (customerId == null || customerId.isBlank()) {
            throw new InvalidLoanApplicationException("customer id is required");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new InvalidLoanApplicationException("customer name is required");
        }
        if (dateOfBirth == null || monthlyIncome == null) {
            throw new InvalidLoanApplicationException(
                "date of birth and monthly income are required for customer " + customerId);
        }
        customerId = customerId.trim();
        fullName = fullName.trim();
    }
}
