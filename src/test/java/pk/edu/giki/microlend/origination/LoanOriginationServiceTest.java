package pk.edu.giki.microlend.origination;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;
import pk.edu.giki.microlend.products.FlatRateProduct;
import pk.edu.giki.microlend.products.LoanProduct;
import pk.edu.giki.microlend.products.ProductCatalogue;
import pk.edu.giki.microlend.products.Schedule;

/**
 * Tests for {@link LoanOriginationService}: an application is evaluated against the
 * eligibility rules (BR-01 to BR-10) with the borrower's recorded history, and an approved
 * loan is opened with its schedule at the graded rate (I-03; FR-01 to FR-08).
 */
class LoanOriginationServiceTest {

    private static final LocalDate DISBURSED = LocalDate.of(2027, 1, 15);
    private static final LoanId NEW_ID = LoanId.of("LN-100");
    private static final int BASE_RATE_BP = 1800;

    private final List<OpenedLoan> opened = new ArrayList<>();

    private static Money money(final String amount) {
        return Money.of(new BigDecimal(amount));
    }

    private static Borrower borrower() {
        return new Borrower("C-1", "Ayesha Khan", LocalDate.of(1990, 5, 1), money("50000.00"));
    }

    private static NewLoanRequest request(final String amount, final int graceMonths) {
        return new NewLoanRequest(borrower(), "FLAT-18", money(amount), 12, graceMonths, DISBURSED);
    }

    private static NewLoanRequest application(final String amount, final int tenureMonths,
                                              final String monthlyIncome) {
        final Borrower borrower = new Borrower("C-1", "Ayesha Khan", LocalDate.of(1990, 5, 1),
            money(monthlyIncome));
        return new NewLoanRequest(borrower, "FLAT-18", money(amount), tenureMonths, 0, DISBURSED);
    }

    private static ProductCatalogue catalogue() {
        final Map<String, LoanProduct> products = Map.of("FLAT-18", new FlatRateProduct("FLAT-18",
            BASE_RATE_BP, money("10000.00"), money("500000.00"), 3, 24));
        return new ProductCatalogue() {
            @Override
            public Optional<LoanProduct> find(final String code) {
                return Optional.ofNullable(products.get(code));
            }

            @Override
            public Optional<LoanProduct> findForLoan(final LoanId loanId) {
                return Optional.empty();
            }
        };
    }

    private LoanOriginationService service(final BorrowerHistory history) {
        return new LoanOriginationService(catalogue(), customerId -> history, opened::add,
            () -> NEW_ID);
    }

    @Test
    @DisplayName("a first-time borrower is graded B: 80% of the amount at base rate + 1.50%")
    void firstTimeBorrowerIsGradeB() {
        final OriginationOutcome outcome =
            service(BorrowerHistory.none()).originate(request("100000.00", 0));

        assertTrue(outcome.isApproved());
        final OpenedLoan loan = outcome.loan().orElseThrow();
        assertEquals(NEW_ID, loan.id());
        assertEquals(RiskGrade.B, loan.grade());
        assertEquals(money("80000.00"), loan.principal());
        assertEquals(BASE_RATE_BP + 150, loan.annualRateBp());
        assertEquals(DISBURSED, loan.disbursedOn());
        assertEquals("FLAT-18", loan.productCode());
        assertEquals(12, loan.schedule().instalments().size());
        assertEquals(money("80000.00"), loan.schedule().totalPrincipal());
        assertEquals(List.of(loan), opened);
    }

    @Test
    @DisplayName("repeat borrower with worst DPD 61 is graded C on an 18% product and scheduled at 21% (DEF-025, BR-09)")
    void gradeCSchedulesAtBasePlusSpread() {
        final BorrowerHistory history = new BorrowerHistory(Money.ZERO, 0, 1, 61, false);

        final OpenedLoan loan = service(history).originate(request("100000.00", 0))
            .loan().orElseThrow();

        assertEquals(RiskGrade.C, loan.grade());
        assertEquals(money("60000.00"), loan.principal());
        assertEquals(2100, loan.annualRateBp());
        assertEquals(money("12600.00"), loan.schedule().totalInterest());
    }

    @Test
    @DisplayName("a repeat borrower with a clean record is graded A: the full amount at base rate")
    void repeatBorrowerIsGradeA() {
        final BorrowerHistory history = new BorrowerHistory(Money.ZERO, 0, 1, 10, false);

        final OpenedLoan loan = service(history).originate(request("100000.00", 0))
            .loan().orElseThrow();

        assertEquals(RiskGrade.A, loan.grade());
        assertEquals(money("100000.00"), loan.principal());
        assertEquals(BASE_RATE_BP, loan.annualRateBp());
    }

    @Test
    @DisplayName("a grace month moves the first due date to two months after disbursement (BR-13)")
    void graceMonthDefersFirstInstalment() {
        final Schedule schedule = service(BorrowerHistory.none())
            .originate(request("100000.00", 1)).loan().orElseThrow().schedule();

        assertEquals(LocalDate.of(2027, 3, 15), schedule.instalments().get(0).dueDate());
    }

    @Test
    @DisplayName("the recorded history is used: a third active loan is rejected and nothing is opened")
    void historyDrivesTheRules() {
        final BorrowerHistory twoActive = new BorrowerHistory(money("2000.00"), 2, 2, 0, false);

        final OriginationOutcome outcome = service(twoActive).originate(request("100000.00", 0));

        assertFalse(outcome.isApproved());
        assertEquals(Optional.of(RejectionReason.ACTIVE_LOAN_LIMIT), outcome.reason());
        assertTrue(outcome.loan().isEmpty());
        assertTrue(opened.isEmpty());
    }

    @Test
    @DisplayName("DEF-040: the request's grace months reach the age rule, so maturity at 66 is rejected")
    void graceMonthsReachTheAgeRule() {
        final Borrower turns66 = new Borrower("C-1", "Ayesha Khan",
            DISBURSED.plusMonths(12).minusYears(66).plusMonths(2), money("50000.00"));
        final NewLoanRequest withGrace = new NewLoanRequest(turns66, "FLAT-18",
            money("100000.00"), 12, 3, DISBURSED);

        final OriginationOutcome outcome = service(BorrowerHistory.none()).originate(withGrace);

        assertEquals(Optional.of(RejectionReason.AGE), outcome.reason());
        assertTrue(opened.isEmpty());
    }

    @Test
    @DisplayName("an amount above the product band is rejected as outside the band, not thrown")
    void amountAboveBandIsRejected() {
        final OriginationOutcome outcome =
            service(BorrowerHistory.none()).originate(request("600000.00", 0));

        assertEquals(Optional.of(RejectionReason.OUTSIDE_PRODUCT_BAND), outcome.reason());
        assertTrue(opened.isEmpty());
    }

    /**
     * BR-04 counts the new loan's own instalment. On a 1,000.00 income every edge of the
     * FLAT-18 band (amount 10,000.00 to 500,000.00, tenure 3 to 24 months) has an
     * instalment above 40% of income, so each is rejected for the burden, not approved.
     * The edges pin the band check that decides whether the instalment is estimated.
     */
    @ParameterizedTest(name = "{0} over {1} months")
    @CsvSource({"10000.00, 12", "500000.00, 12", "100000.00, 3", "100000.00, 24"})
    @DisplayName("BR-04 at each band edge: the new instalment counts towards the burden")
    void newInstalmentCountsAtEveryBandEdge(final String amount, final int tenureMonths) {
        final OriginationOutcome outcome = service(BorrowerHistory.none())
            .originate(application(amount, tenureMonths, "1000.00"));

        assertEquals(Optional.of(RejectionReason.BURDEN_RATIO), outcome.reason());
        assertTrue(opened.isEmpty());
    }

    @Test
    @DisplayName("one paisa below the band: no instalment is estimated, the band is the reason")
    void belowTheBandTheBandIsTheReason() {
        final OriginationOutcome outcome = service(BorrowerHistory.none())
            .originate(application("9999.99", 12, "1000.00"));

        assertEquals(Optional.of(RejectionReason.OUTSIDE_PRODUCT_BAND), outcome.reason());
        assertTrue(opened.isEmpty());
    }

    @Test
    @DisplayName("an unknown product code is refused before anything is evaluated")
    void unknownProductIsRefused() {
        final NewLoanRequest unknown = new NewLoanRequest(borrower(), "NO-SUCH",
            money("100000.00"), 12, 0, DISBURSED);

        assertThrows(InvalidLoanApplicationException.class,
            () -> service(BorrowerHistory.none()).originate(unknown));
        assertTrue(opened.isEmpty());
    }

    @Test
    @DisplayName("a request without a customer id or name is refused at the boundary")
    void requestIsValidated() {
        assertThrows(InvalidLoanApplicationException.class,
            () -> new Borrower(" ", "Ayesha Khan", LocalDate.of(1990, 5, 1), money("50000.00")));
        assertThrows(InvalidLoanApplicationException.class,
            () -> new Borrower("C-1", "", LocalDate.of(1990, 5, 1), money("50000.00")));
        assertThrows(InvalidLoanApplicationException.class,
            () -> new NewLoanRequest(borrower(), "FLAT-18", money("100000.00"), 12, -1, DISBURSED));
    }

    @Test
    @DisplayName("an opened loan whose schedule does not repay its principal is refused")
    void openedLoanMustMatchItsSchedule() {
        final OpenedLoan loan = service(BorrowerHistory.none())
            .originate(request("100000.00", 0)).loan().orElseThrow();

        assertThrows(InvalidLoanApplicationException.class, () -> new OpenedLoan(loan.id(),
            loan.borrower(), loan.productCode(), money("90000.00"), loan.annualRateBp(),
            loan.grade(), loan.disbursedOn(), loan.schedule()));
    }
}
