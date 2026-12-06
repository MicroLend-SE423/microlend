package pk.edu.giki.microlend.web;

/**
 * {@code GET /portfolio}: form requesting a portfolio risk and collection report as at a chosen
 * business date (contract C-1, FR-29, FR-30, BR-39).
 */
public final class PortfolioFormPage implements PageHandler {

    @Override
    public WebResponse handle(final WebRequest request) {
        return WebResponse.ok(Html.page("Portfolio report",
            "<form method=\"post\" action=\"/portfolio\">"
                + Html.field("As at business date (YYYY-MM-DD)", PortfolioPage.AS_AT, "date")
                + "<button type=\"submit\">Generate portfolio report</button></form>"
                + Html.backLink()));
    }
}
