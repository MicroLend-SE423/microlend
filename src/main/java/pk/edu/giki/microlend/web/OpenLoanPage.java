package pk.edu.giki.microlend.web;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.regex.Pattern;
import pk.edu.giki.microlend.common.LoanDomainException;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.origination.Borrower;
import pk.edu.giki.microlend.origination.LoanOriginationService;
import pk.edu.giki.microlend.origination.NewLoanRequest;
import pk.edu.giki.microlend.origination.OpenedLoan;
import pk.edu.giki.microlend.origination.OriginationOutcome;
import pk.edu.giki.microlend.persistence.PersistenceException;
import pk.edu.giki.microlend.products.Instalment;

/**
 * {@code POST /loans}: evaluates a new-loan application and, if it is approved, opens the
 * loan (open item I-03; FR-01 to FR-07). An approval shows the loan's id, grade, rate and
 * schedule; a rejection shows its reason with 422 (BR-08); malformed input or an unknown
 * product is 400; a storage failure is 503. Amounts must be plain decimals with at most two
 * places, so no exponent form reaches the arithmetic (as DEF-034).
 */
public final class OpenLoanPage implements PageHandler {

    static final String CUSTOMER_ID = "customer_id";
    static final String FULL_NAME = "full_name";
    static final String DATE_OF_BIRTH = "date_of_birth";
    static final String MONTHLY_INCOME = "monthly_income";
    static final String PRODUCT = "product";
    static final String AMOUNT = "amount";
    static final String TENURE_MONTHS = "tenure_months";
    static final String GRACE_MONTHS = "grace_months";
    static final String DISBURSEMENT_DATE = "disbursement_date";

    private static final Pattern PLAIN_AMOUNT = Pattern.compile("\\d{1,12}(\\.\\d{1,2})?");
    private static final String NOT_OPENED = "Loan not opened";

    private final LoanOriginationService origination;

    /**
     * Creates the page.
     *
     * @param origination opens approved loans, normally {@code CompositionRoot.originationService()}
     * @throws NullPointerException if the service is null
     */
    public OpenLoanPage(final LoanOriginationService origination) {
        this.origination = Objects.requireNonNull(origination, "origination service is required");
    }

    @Override
    public WebResponse handle(final WebRequest request) {
        final OriginationOutcome outcome;
        try {
            outcome = origination.originate(application(request));
        } catch (PersistenceException failed) {
            return answer(WebResponse.UNAVAILABLE, failed.getMessage());
        } catch (NumberFormatException | DateTimeException | LoanDomainException invalid) {
            // DateTimeException, not only its parse subclass: a year such as +999999999
            // parses, and adding the tenure to it then throws.
            return answer(WebResponse.BAD_REQUEST, "Invalid input: " + invalid.getMessage());
        }
        if (!outcome.isApproved()) {
            return answer(WebResponse.UNPROCESSABLE,
                "Application rejected: " + outcome.reason().orElseThrow());
        }
        return WebResponse.ok(Html.page("Loan opened",
            opened(outcome.loan().orElseThrow()) + Html.backLink()));
    }

    private static NewLoanRequest application(final WebRequest request) {
        return new NewLoanRequest(
            new Borrower(request.field(CUSTOMER_ID), request.field(FULL_NAME),
                LocalDate.parse(request.field(DATE_OF_BIRTH)),
                amount(request.field(MONTHLY_INCOME))),
            request.field(PRODUCT), amount(request.field(AMOUNT)),
            Integer.parseInt(request.field(TENURE_MONTHS)),
            Integer.parseInt(request.field(GRACE_MONTHS)),
            LocalDate.parse(request.field(DISBURSEMENT_DATE)));
    }

    private static Money amount(final String text) {
        if (!PLAIN_AMOUNT.matcher(text).matches()) {
            throw new NumberFormatException("an amount is digits with at most two decimal"
                + " places, for example 100000.00: '" + text + "'");
        }
        return Money.of(new BigDecimal(text));
    }

    private static WebResponse answer(final int status, final String message) {
        return new WebResponse(status, Html.page(NOT_OPENED,
            "<p>" + Html.escape(message) + "</p>" + Html.backLink()));
    }

    private static String opened(final OpenedLoan loan) {
        final StringBuilder html = new StringBuilder(1024)
            .append("<p>Loan <strong>").append(Html.escape(loan.id().value()))
            .append("</strong> opened for ").append(Html.escape(loan.borrower().fullName()))
            .append(": grade ").append(loan.grade())
            .append(", PKR ").append(loan.principal().toPlainString())
            .append(" at ").append(BigDecimal.valueOf(loan.annualRateBp(), 2).toPlainString())
            .append("% a year on ").append(Html.escape(loan.productCode()))
            .append(", disbursed on ").append(loan.disbursedOn()).append(".</p>")
            .append("<table><tr><th>No.</th><th>Due</th><th>Principal</th><th>Interest</th>")
            .append("<th>Total</th></tr>");
        for (final Instalment instalment : loan.schedule().instalments()) {
            html.append("<tr><td>").append(instalment.sequence())
                .append("</td><td>").append(instalment.dueDate())
                .append("</td><td>").append(instalment.principal().toPlainString())
                .append("</td><td>").append(instalment.interest().toPlainString())
                .append("</td><td>").append(instalment.total().toPlainString())
                .append("</td></tr>");
        }
        return html.append("</table>").toString();
    }
}
