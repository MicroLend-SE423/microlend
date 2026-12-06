package pk.edu.giki.microlend.web;

/** {@code GET /loans/new}: the new-loan form (open item I-03), posted to {@code /loans}. */
public final class NewLoanFormPage implements PageHandler {

    @Override
    public WebResponse handle(final WebRequest request) {
        return WebResponse.ok(Html.page("New loan",
            "<form method=\"post\" action=\"/loans\">"
                + Html.field("Customer id (CNIC)", OpenLoanPage.CUSTOMER_ID, "text")
                + Html.field("Full name", OpenLoanPage.FULL_NAME, "text")
                + Html.field("Date of birth", OpenLoanPage.DATE_OF_BIRTH, "date")
                + Html.field("Monthly income (PKR)", OpenLoanPage.MONTHLY_INCOME, "text")
                + Html.field("Product code (FLAT-18, RB-24, BUL-20)", OpenLoanPage.PRODUCT, "text")
                + Html.field("Amount (PKR)", OpenLoanPage.AMOUNT, "text")
                + Html.field("Tenure (months)", OpenLoanPage.TENURE_MONTHS, "number")
                + Html.field("Grace period (months)", OpenLoanPage.GRACE_MONTHS, "number")
                + Html.field("Disbursement date", OpenLoanPage.DISBURSEMENT_DATE, "date")
                + "<button type=\"submit\">Apply</button></form>" + Html.backLink()));
    }
}
