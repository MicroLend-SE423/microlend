package pk.edu.giki.microlend.origination;

import java.util.Objects;
import java.util.function.Supplier;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.products.LoanProduct;
import pk.edu.giki.microlend.products.ProductCatalogue;
import pk.edu.giki.microlend.products.Schedule;

/**
 * Opens a loan from an application (open item I-03): the eligibility rules decide with the
 * borrower's recorded history, the product generates the schedule for the approved amount,
 * and the loan book records the loan, its schedule and its disbursement together.
 *
 * <p>A rejection records nothing. The loan's rate is the product's base rate plus the grade's
 * spread (BR-09), stored with the loan and used to generate its schedule (contract C-3,
 * DEF-025). The history read and the opening run as one unit in the loan book, so two
 * applications at once from one customer cannot both pass BR-03 (DEF-048).</p>
 */
public final class LoanOriginationService {

    private final ProductCatalogue products;
    private final BorrowerHistoryLookup histories;
    private final LoanBook book;
    private final Supplier<LoanId> ids;

    /**
     * Creates the service.
     *
     * @param products the product catalogue
     * @param histories reads a customer's loan history
     * @param book records an opened loan
     * @param ids issues a new loan identifier
     * @throws NullPointerException if any argument is null
     */
    public LoanOriginationService(final ProductCatalogue products,
                                  final BorrowerHistoryLookup histories, final LoanBook book,
                                  final Supplier<LoanId> ids) {
        this.products = Objects.requireNonNull(products, "products are required");
        this.histories = Objects.requireNonNull(histories, "histories are required");
        this.book = Objects.requireNonNull(book, "book is required");
        this.ids = Objects.requireNonNull(ids, "ids are required");
    }

    /**
     * Evaluates a request and, if it is approved, opens the loan.
     *
     * @param request the validated request
     * @return the opened loan, or the reason it was rejected
     * @throws InvalidLoanApplicationException if the product code is unknown
     */
    public OriginationOutcome originate(final NewLoanRequest request) {
        Objects.requireNonNull(request, "request is required");
        final LoanProduct product = products.find(request.productCode())
            .orElseThrow(() -> new InvalidLoanApplicationException(
                "unknown product '" + request.productCode() + "'"));
        return book.atomically(() -> decideAndOpen(request, product));
    }

    private OriginationOutcome decideAndOpen(final NewLoanRequest request,
                                             final LoanProduct product) {
        final Decision decision = EligibilityEvaluator
            .standard(application -> monthlyInstalment(product, application))
            .evaluate(applicationFor(request, product));
        if (!decision.isApproved()) {
            return OriginationOutcome.rejected(decision);
        }
        final RiskGrade grade = decision.grade().orElseThrow();
        final Money amount = decision.approvedAmount().orElseThrow();
        final int rateBp = product.annualRateBp()
            + grade.spreadPercent().movePointRight(2).intValueExact();
        final Schedule schedule = product.generateSchedule(amount, request.tenureMonths(),
            request.disbursementDate(), request.graceMonths(), rateBp);
        final OpenedLoan loan = new OpenedLoan(ids.get(), request.borrower(), product.code(),
            amount, rateBp, grade, request.disbursementDate(), schedule);
        book.open(loan);
        return OriginationOutcome.approved(loan, decision);
    }

    private LoanApplication applicationFor(final NewLoanRequest request,
                                           final LoanProduct product) {
        final Borrower borrower = request.borrower();
        final BorrowerHistory history = histories.historyOf(borrower.customerId());
        final Applicant applicant = new Applicant(borrower.dateOfBirth(), borrower.monthlyIncome(),
            history.existingMonthlyInstalments(), history.activeLoans(), history.earlierLoans(),
            history.worstDaysPastDue(), history.priorWriteOff());
        return new LoanApplication(applicant, request.requestedAmount(), request.tenureMonths(),
            request.graceMonths(), request.disbursementDate(), new ProductBand(product.minAmount(), product.maxAmount(),
                product.minTenureMonths(), product.maxTenureMonths()));
    }

    /**
     * The new loan's regular monthly instalment at the product's base rate, for the burden
     * ratio (BR-04): the first instalment of a schedule with no grace period.
     *
     * <p>A product only generates schedules inside its band, so for an amount or tenure
     * outside it no instalment is estimated and the burden counts the existing loans only.
     * Such an application is still rejected, by the band rule (BR-06, BR-07), which runs
     * after the burden rule; if the burden were also exceeded, the band is the reason given.
     * This reading of BR-08 is recorded in the business rules change log, version 1.3.</p>
     */
    private static Money monthlyInstalment(final LoanProduct product,
                                           final LoanApplication application) {
        final ProductBand band = application.product();
        final Money amount = application.requestedAmount();
        final int tenure = application.tenureMonths();
        if (amount.compareTo(band.minAmount()) < 0 || amount.isGreaterThan(band.maxAmount())
            || tenure < band.minTenureMonths() || tenure > band.maxTenureMonths()) {
            return Money.ZERO;
        }
        return product.generateSchedule(amount, tenure, application.disbursementDate())
            .instalments().get(0).total();
    }
}
