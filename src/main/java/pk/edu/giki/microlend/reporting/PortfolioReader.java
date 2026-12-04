package pk.edu.giki.microlend.reporting;

import java.util.List;

/**
 * Read-only role supplying every loan and its schedule for portfolio reporting
 * (M1 section 3.3, dependency inversion; FR-29, FR-30).
 */
@FunctionalInterface
public interface PortfolioReader {

    /**
     * Returns every loan in the portfolio with its schedule, ordered by loan id.
     *
     * @return an unmodifiable list of loans
     */
    List<PortfolioLoan> allLoans();
}
