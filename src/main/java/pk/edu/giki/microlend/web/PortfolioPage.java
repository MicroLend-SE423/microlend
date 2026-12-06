package pk.edu.giki.microlend.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Objects;
import pk.edu.giki.microlend.reporting.PortfolioLoanSummary;
import pk.edu.giki.microlend.reporting.PortfolioReport;
import pk.edu.giki.microlend.reporting.PortfolioReporter;

/**
 * {@code POST /portfolio}: produces the portfolio report (PAR30, provision coverage, collection
 * efficiency and per-loan breakdown) as at the chosen business date (contract C-1, FR-29,
 * FR-30, BR-36 to BR-39).
 */
public final class PortfolioPage implements PageHandler {

    static final String AS_AT = "asAt";

    private final PortfolioReporter reporter;

    /**
     * Creates the portfolio report page handler.
     *
     * @param reporter computes portfolio metrics as at a business date
     * @throws NullPointerException if {@code reporter} is null
     */
    public PortfolioPage(final PortfolioReporter reporter) {
        this.reporter = Objects.requireNonNull(reporter, "portfolio reporter is required");
    }

    @Override
    public WebResponse handle(final WebRequest request) {
        final LocalDate asAt;
        try {
            asAt = LocalDate.parse(request.field(AS_AT));
        } catch (DateTimeParseException badDate) {
            return new WebResponse(WebResponse.BAD_REQUEST, Html.page("Portfolio report error",
                "<p>Invalid business date: " + Html.escape(badDate.getMessage()) + "</p>"
                    + "<p><a href=\"/portfolio\">Try again</a></p>" + Html.backLink()));
        }
        return WebResponse.ok(Html.page("Portfolio report", renderHtml(reporter.reportAsAt(asAt))));
    }

    private static String renderHtml(final PortfolioReport report) {
        final StringBuilder body = new StringBuilder();
        body.append("<p>As at business date: ").append(Html.escape(report.asAt().toString()))
            .append("</p><ul>")
            .append("<li>PAR30: ").append(Html.escape(report.par30Percent().toPlainString()))
            .append("% (").append(Html.escape(report.par30Outstanding().toPlainString()))
            .append(" / ").append(Html.escape(report.totalOutstanding().toPlainString()))
            .append(")</li>")
            .append("<li>Provision coverage: ")
            .append(Html.escape(report.provisionCoveragePercent().toPlainString()))
            .append("% (").append(Html.escape(report.totalProvision().toPlainString()))
            .append(" / ").append(Html.escape(report.nonStandardOutstanding().toPlainString()))
            .append(")</li>")
            .append("<li>Collection efficiency: ")
            .append(Html.escape(report.collectionEfficiencyPercent().toPlainString()))
            .append("% (").append(Html.escape(report.amountCollected().toPlainString()))
            .append(" / ").append(Html.escape(report.amountDue().toPlainString()))
            .append(")</li></ul>");
        appendLoanTable(body, report);
        body.append("<p><a href=\"/portfolio\">Choose another date</a></p>")
            .append(Html.backLink());
        return body.toString();
    }

    private static void appendLoanTable(final StringBuilder body, final PortfolioReport report) {
        if (report.loans().isEmpty()) {
            body.append("<p>No loans disbursed on or before this date.</p>");
            return;
        }
        body.append("<table border=\"1\"><thead><tr><th>Loan</th><th>Outstanding</th>"
            + "<th>DPD</th><th>Classification</th><th>Provision</th>"
            + "<th>Due</th><th>Collected</th></tr></thead><tbody>");
        for (final PortfolioLoanSummary loan : report.loans()) {
            body.append("<tr><td>").append(Html.escape(loan.loanId().value()))
                .append("</td><td>").append(Html.escape(loan.outstandingPrincipal().toPlainString()))
                .append("</td><td>").append(loan.daysPastDue())
                .append("</td><td>").append(Html.escape(loan.classification().name()))
                .append("</td><td>").append(Html.escape(loan.provision().toPlainString()))
                .append("</td><td>").append(Html.escape(loan.amountDue().toPlainString()))
                .append("</td><td>").append(Html.escape(loan.amountCollected().toPlainString()))
                .append("</td></tr>");
        }
        body.append("</tbody></table>");
    }
}
