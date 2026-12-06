package pk.edu.giki.microlend.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import pk.edu.giki.microlend.common.InvalidLoanIdException;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.reporting.Balance;
import pk.edu.giki.microlend.reporting.InvalidStatementRangeException;
import pk.edu.giki.microlend.reporting.Statement;
import pk.edu.giki.microlend.reporting.StatementLine;
import pk.edu.giki.microlend.reporting.StatementRenderer;

/**
 * {@code POST /statement}: renders a loan's customer statement over the requested inclusive
 * date range (contract C-1, FR-28, BR-35).
 */
public final class StatementPage implements PageHandler {

    static final String LOAN_ID = "loanId";
    static final String FROM = "from";
    static final String TO = "to";

    private final StatementRenderer renderer;

    /**
     * Creates the statement page handler.
     *
     * @param renderer renders statements from the read-only ledger
     * @throws NullPointerException if {@code renderer} is null
     */
    public StatementPage(final StatementRenderer renderer) {
        this.renderer = Objects.requireNonNull(renderer, "statement renderer is required");
    }

    @Override
    public WebResponse handle(final WebRequest request) {
        final Statement statement;
        try {
            final LoanId loanId = LoanId.of(request.form().getOrDefault(LOAN_ID, ""));
            final LocalDate from = LocalDate.parse(request.field(FROM));
            final LocalDate to = LocalDate.parse(request.field(TO));
            statement = renderer.render(loanId, from, to);
        } catch (InvalidLoanIdException | DateTimeParseException | InvalidStatementRangeException e) {
            return new WebResponse(WebResponse.BAD_REQUEST, Html.page("Statement not rendered",
                "<p>Invalid input: " + Html.escape(e.getMessage()) + "</p>"
                    + "<p><a href=\"/statement\">Try again</a></p>" + Html.backLink()));
        }
        return WebResponse.ok(Html.page("Customer statement", renderHtml(statement)));
    }

    private static String renderHtml(final Statement statement) {
        final StringBuilder body = new StringBuilder();
        body.append("<p>Loan ").append(Html.escape(statement.loanId().value()))
            .append(" (").append(Html.escape(statement.from().toString()))
            .append(" to ").append(Html.escape(statement.to().toString())).append(")</p>")
            .append("<p>Opening balance: ").append(formatBalance(statement.openingBalance()))
            .append("</p>");
        if (statement.lines().isEmpty()) {
            body.append("<p>No ledger entries in this range.</p>");
        } else {
            body.append("<table border=\"1\"><thead><tr><th>Posted</th><th>Type</th>"
                + "<th>Debit</th><th>Credit</th><th>Balance</th><th>Note</th></tr></thead><tbody>");
            for (final StatementLine line : statement.lines()) {
                body.append("<tr><td>").append(Html.escape(line.entry().postedAt().toString()))
                    .append("</td><td>").append(Html.escape(line.entry().type().name()))
                    .append("</td><td>").append(Html.escape(line.entry().debit().toPlainString()))
                    .append("</td><td>").append(Html.escape(line.entry().credit().toPlainString()))
                    .append("</td><td>").append(formatBalance(line.balance()))
                    .append("</td><td>").append(Html.escape(line.entry().reason().orElse("")))
                    .append("</td></tr>");
            }
            body.append("</tbody></table>");
        }
        body.append("<p>Closing balance: ").append(formatBalance(statement.closingBalance()))
            .append("</p><p><a href=\"/statement\">Another statement</a></p>")
            .append(Html.backLink());
        return body.toString();
    }

    private static String formatBalance(final Balance balance) {
        return Html.escape(balance.amount().toPlainString() + " " + balance.side().name());
    }
}
