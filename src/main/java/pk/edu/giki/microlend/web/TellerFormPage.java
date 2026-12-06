package pk.edu.giki.microlend.web;

/** {@code GET /}: the teller's cash-payment form, with links to end of day and a new loan. */
final class TellerFormPage implements PageHandler {

    @Override
    public WebResponse handle(final WebRequest request) {
        return WebResponse.ok(Html.page("Teller posting",
            "<form method=\"post\" action=\"/repayments\">"
                + Html.field("Loan id", RepaymentPage.LOAN_ID, "text")
                + Html.field("Amount (PKR)", RepaymentPage.AMOUNT, "text")
                + Html.field("Business date (YYYY-MM-DD)", RepaymentPage.BUSINESS_DATE, "date")
                + Html.field("Operator", RepaymentPage.OPERATOR, "text")
                + "<button type=\"submit\">Post cash payment</button></form>"
                + "<p><a href=\"/end-of-day\">End of day</a>"
                + " | <a href=\"/loans/new\">New loan</a>"
                + " | <a href=\"/statement\">Customer statement</a>"
                + " | <a href=\"/portfolio\">Portfolio report</a></p>"));
    }
}
