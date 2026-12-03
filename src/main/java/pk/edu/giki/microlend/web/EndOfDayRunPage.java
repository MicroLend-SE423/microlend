package pk.edu.giki.microlend.web;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import pk.edu.giki.microlend.common.LoanDomainException;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.delinquency.ClassificationChangeEvent;
import pk.edu.giki.microlend.delinquency.EodReport;

/**
 * {@code POST /end-of-day}: runs the end-of-day engine for the submitted
 * business date and shows its report, or a 503 page if the run failed as a
 * whole.
 */
final class EndOfDayRunPage implements PageHandler {

    static final String BUSINESS_DATE = "businessDate";

    private static final String NOT_RUN = "End of day not run";

    private final Function<LocalDate, EodReport> endOfDay;

    EndOfDayRunPage(final Function<LocalDate, EodReport> endOfDay) {
        this.endOfDay = Objects.requireNonNull(endOfDay, "end-of-day runner is required");
    }

    @Override
    public WebResponse handle(final WebRequest request) {
        final LocalDate businessDate;
        try {
            businessDate = LocalDate.parse(request.field(BUSINESS_DATE));
        } catch (DateTimeParseException e) {
            return new WebResponse(WebResponse.BAD_REQUEST, Html.page(NOT_RUN,
                "<p>Invalid business date: " + Html.escape(e.getParsedString()) + "</p>"
                    + Html.backLink()));
        }
        final EodReport report;
        try {
            report = endOfDay.apply(businessDate);
        } catch (LoanDomainException | IllegalStateException failed) {
            return new WebResponse(WebResponse.UNAVAILABLE, Html.page(NOT_RUN,
                "<p>" + Html.escape(failed.getMessage()) + "</p>" + Html.backLink()));
        }
        return WebResponse.ok(Html.page("End of day " + businessDate,
            summary(report) + Html.backLink()));
    }

    private static String summary(final EodReport report) {
        final StringBuilder html = new StringBuilder(512)
            .append("<p>Business date: ").append(report.businessDate())
            .append("</p><p>Loans recorded: ").append(report.recorded())
            .append("; already recorded for this or a later date: ")
            .append(report.alreadyRecorded())
            .append("</p><p>Penalty accrued: ")
            .append(Html.escape(report.penaltyAccrued().toPlainString()))
            .append("</p><h2>Classification changes</h2><ul>");
        for (final ClassificationChangeEvent change : report.classificationChanges()) {
            html.append("<li>").append(Html.escape(change.loanId().value())).append(": ")
                .append(change.from()).append(" to ").append(change.to()).append("</li>");
        }
        html.append("</ul><h2>Due for write-off (over 180 days)</h2><ul>");
        for (final LoanId loan : report.writeOffsDue()) {
            html.append("<li>").append(Html.escape(loan.value())).append("</li>");
        }
        html.append("</ul><h2>Failed (nothing written)</h2><ul>");
        for (final Map.Entry<LoanId, String> failure : report.failures().entrySet()) {
            html.append("<li>").append(Html.escape(failure.getKey().value())).append(": ")
                .append(Html.escape(failure.getValue())).append("</li>");
        }
        return html.append("</ul>").toString();
    }
}
