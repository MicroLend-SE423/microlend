package pk.edu.giki.microlend.web;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import pk.edu.giki.microlend.common.InvalidLoanIdException;
import pk.edu.giki.microlend.common.InvalidMoneyException;
import pk.edu.giki.microlend.common.LoanDomainException;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.ledger.DuplicatePaymentException;
import pk.edu.giki.microlend.ledger.InvalidRepaymentException;
import pk.edu.giki.microlend.ledger.LoanClosedException;
import pk.edu.giki.microlend.ledger.LoanNotFoundException;
import pk.edu.giki.microlend.ledger.PostingResult;
import pk.edu.giki.microlend.ledger.RepaymentCommand;
import pk.edu.giki.microlend.ledger.RepaymentPoster;

/**
 * {@code POST /repayments}: validates the teller form at this boundary, posts
 * the cash payment through the teller chain as the operator named on the form,
 * and shows the receipt or the reason it was refused.
 */
final class RepaymentPage implements PageHandler {

    static final String LOAN_ID = "loanId";
    static final String AMOUNT = "amount";
    static final String BUSINESS_DATE = "businessDate";
    static final String OPERATOR = "operator";

    /**
     * The largest cash payment a teller can post at once (DEF-014): ten times the
     * largest product's maximum loan (RB-24, PKR 1,000,000.00), so even a full early
     * payoff with interest and penalty is never refused at the counter. A boundary
     * check on input, not a business rule; amounts above the payoff are refused later
     * by the poster.
     */
    static final Money TELLER_LIMIT = Money.of(new BigDecimal("10000000.00"));

    private static final BigDecimal LIMIT_AMOUNT = new BigDecimal(TELLER_LIMIT.toPlainString());

    /** Decimal places a typed amount may carry; more is refused before rescaling. */
    private static final int MAX_DECIMALS = 2;

    private static final String NOT_POSTED = "Payment not posted";

    private final RepaymentPoster tellerPoster;
    private final OperatorContext operator;

    RepaymentPage(final RepaymentPoster tellerPoster, final OperatorContext operator) {
        this.tellerPoster = Objects.requireNonNull(tellerPoster, "teller poster is required");
        this.operator = Objects.requireNonNull(operator, "operator context is required");
    }

    @Override
    public WebResponse handle(final WebRequest request) {
        final RepaymentCommand command;
        try {
            final BigDecimal amount = new BigDecimal(request.field(AMOUNT));
            // Bounds first: compareTo and scale() read the exponent and never expand
            // the number, while Money.of rescales it, which for 1e10000000 costs seconds.
            if (amount.abs().compareTo(LIMIT_AMOUNT) > 0) {
                return invalid("the amount is above the teller limit of "
                    + TELLER_LIMIT.toPlainString());
            }
            if (amount.scale() > MAX_DECIMALS) {
                return invalid("the amount carries more than " + MAX_DECIMALS
                    + " decimal places");
            }
            command = RepaymentCommand.cash(LoanId.of(request.form().getOrDefault(LOAN_ID, "")),
                Money.of(amount), LocalDate.parse(request.field(BUSINESS_DATE)));
        } catch (NumberFormatException | ArithmeticException | DateTimeParseException
                 | InvalidMoneyException | InvalidLoanIdException | InvalidRepaymentException e) {
            return invalid(e.getMessage());
        }
        try {
            final PostingResult result = operator.runAs(request.form().get(OPERATOR),
                () -> tellerPoster.post(command));
            return WebResponse.ok(Html.page("Payment posted", receipt(result)));
        } catch (LoanDomainException refused) {
            return new WebResponse(statusFor(refused), Html.page(NOT_POSTED,
                "<p>" + Html.escape(refused.getMessage()) + "</p>" + Html.backLink()));
        }
    }

    private static WebResponse invalid(final String reason) {
        return new WebResponse(WebResponse.BAD_REQUEST, Html.page(NOT_POSTED,
            "<p>Invalid input: " + Html.escape(reason) + "</p>" + Html.backLink()));
    }

    private static int statusFor(final LoanDomainException refused) {
        if (refused instanceof InvalidRepaymentException) {
            return WebResponse.BAD_REQUEST;
        }
        if (refused instanceof LoanNotFoundException) {
            return WebResponse.NOT_FOUND;
        }
        if (refused instanceof LoanClosedException || refused instanceof DuplicatePaymentException) {
            return WebResponse.CONFLICT;
        }
        return WebResponse.UNPROCESSABLE;
    }

    private static String receipt(final PostingResult result) {
        return "<p>Loan " + Html.escape(result.command().loanId().value()) + ": "
            + Html.escape(result.command().amount().toPlainString()) + " posted.</p>"
            + "<p>Split: " + Html.escape(result.allocation().total().toString()) + "</p>"
            + "<p>Outstanding principal now "
            + Html.escape(result.settlement().account().outstandingPrincipal().toPlainString())
            + " (" + Html.escape(result.settlement().kind().name()) + ").</p>" + Html.backLink();
    }
}
