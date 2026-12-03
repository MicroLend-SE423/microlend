package pk.edu.giki.microlend.web;

/** {@code GET /end-of-day}: asks for the business date to run end of day for. */
final class EndOfDayFormPage implements PageHandler {

    @Override
    public WebResponse handle(final WebRequest request) {
        return WebResponse.ok(Html.page("End of day",
            "<form method=\"post\" action=\"/end-of-day\">"
                + Html.field("Business date (YYYY-MM-DD)", EndOfDayRunPage.BUSINESS_DATE, "date")
                + "<button type=\"submit\">Run end of day</button></form>" + Html.backLink()));
    }
}
