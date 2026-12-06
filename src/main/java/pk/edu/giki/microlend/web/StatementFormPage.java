package pk.edu.giki.microlend.web;

/**
 * {@code GET /statement}: form requesting a customer statement by loan id and inclusive date
 * range (contract C-1, FR-28, BR-35).
 */
public final class StatementFormPage implements PageHandler {

    @Override
    public WebResponse handle(final WebRequest request) {
        return WebResponse.ok(Html.page("Customer statement",
            "<form method=\"post\" action=\"/statement\">"
                + Html.field("Loan id", StatementPage.LOAN_ID, "text")
                + Html.field("From (YYYY-MM-DD)", StatementPage.FROM, "date")
                + Html.field("To (YYYY-MM-DD)", StatementPage.TO, "date")
                + "<button type=\"submit\">View statement</button></form>"
                + Html.backLink()));
    }
}
