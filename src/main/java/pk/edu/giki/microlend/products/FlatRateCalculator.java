package pk.edu.giki.microlend.products;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import pk.edu.giki.microlend.common.Money;

/**
 * Flat-rate interest: charged on the original principal for the whole tenure (BR-11).
 *
 * <p>Total interest is {@code principal x rate x tenure / 12}, rounded once. It is spread
 * evenly, and the last month takes whatever rounding is left so the months add up to the
 * total exactly (BR-14). Principal is repaid in equal parts.</p>
 */
public final class FlatRateCalculator implements InterestCalculator {

    @Override
    public List<Money> interestSchedule(final Money principal, final BigDecimal annualRatePercent,
                                        final int tenureMonths) {
        Rounding.requireValid(annualRatePercent, tenureMonths);
        final Money total = Rounding.round(
            Rounding.monthlyInterest(principal, annualRatePercent)
                .multiply(BigDecimal.valueOf(tenureMonths)));
        return evenly(total, tenureMonths);
    }

    @Override
    public List<Money> principalSchedule(final Money principal, final BigDecimal annualRatePercent,
                                         final int tenureMonths) {
        Rounding.requireValid(annualRatePercent, tenureMonths);
        return evenly(principal, tenureMonths);
    }

    /** Splits an amount into equal rounded parts, the last one taking the residue. */
    private static List<Money> evenly(final Money total, final int parts) {
        final BigDecimal exactEach = Rounding.exact(total)
            .divide(BigDecimal.valueOf(parts), Rounding.PRECISION);
        Money each = Rounding.round(exactEach);
        if (Rounding.exact(each).multiply(BigDecimal.valueOf(parts - 1L))
                .compareTo(Rounding.exact(total)) > 0) {
            // When HALF_EVEN rounds up enough to overshoot total, step down 1 paisa so the
            // remaining residue in the final instalment stays non-negative and exact (BR-14).
            each = Money.of(exactEach.setScale(Money.SCALE, RoundingMode.DOWN));
        }
        final List<Money> amounts = new ArrayList<>(parts);
        Money used = Money.ZERO;
        for (int i = 1; i < parts; i++) {
            amounts.add(each);
            used = used.plus(each);
        }
        amounts.add(total.minus(used));
        return List.copyOf(amounts);
    }
}
