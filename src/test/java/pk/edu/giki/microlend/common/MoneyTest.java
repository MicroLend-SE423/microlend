package pk.edu.giki.microlend.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Tests for {@link Money}.
 *
 * <p>Traces to BR-40 and BR-43 in the Business Rules Register, and to
 * constraint C-01: money is never a binary floating-point type.</p>
 */
class MoneyTest {

    @Nested
    @DisplayName("construction enforces the invariants")
    class Construction {

        @Test
        @DisplayName("a negative amount is rejected (BR-43)")
        void rejectsNegativeAmount() {
            assertThrows(InvalidMoneyException.class,
                () -> Money.of(new BigDecimal("-0.01")));
        }

        @Test
        @DisplayName("more than two decimal places is rejected (BR-15)")
        void rejectsExcessiveScale() {
            assertThrows(InvalidMoneyException.class,
                () -> Money.of(new BigDecimal("10.005")));
        }

        /**
         * DEF-043. A monetary column holds paisa in a 64-bit INTEGER (C-04), so no amount
         * needs more than 16 digits before the decimal point. Refusing more is checked on
         * the exponent, before the value is rescaled: {@code 1e10000000} would otherwise
         * be expanded to ten million digits.
         */
        @Test
        @DisplayName("more than 16 digits before the decimal point is refused, without expanding it")
        void rejectsAmountTooLargeToStore() {
            assertEquals("9999999999999999.99",
                Money.of(new BigDecimal("9999999999999999.99")).toPlainString());
            assertThrows(InvalidMoneyException.class,
                () -> Money.of(new BigDecimal("10000000000000000.00")));
            assertThrows(InvalidMoneyException.class,
                () -> Money.of(new BigDecimal("1e10000000")));
        }

        /**
         * DEF-043, review of PR #38. Each value is refused from its scale and precision,
         * which read the exponent, without the value being expanded or printed:
         * {@code 1e-999999999} has 999,999,999 decimal places, and for {@code 1e2147483647}
         * {@code precision - scale} does not fit an {@code int}.
         */
        @ParameterizedTest(name = "{0} is refused")
        @ValueSource(strings = {"1e-999999999", "-1e999999999", "1e2147483647", "-1e-999999999"})
        @DisplayName("an extreme exponent is refused as invalid money, never expanded")
        void extremeExponentIsRefused(final String amount) {
            final BigDecimal value = new BigDecimal(amount);
            assertThrows(InvalidMoneyException.class, () -> Money.of(value));
        }

        @Test
        @DisplayName("null is rejected rather than stored")
        void rejectsNull() {
            assertThrows(InvalidMoneyException.class, () -> Money.of(null));
        }

        @Test
        @DisplayName("a value is normalised to scale 2")
        void normalisesScale() {
            assertEquals("5.00", Money.of(new BigDecimal("5")).toPlainString());
        }

        @Test
        @DisplayName("zero is permitted")
        void permitsZero() {
            assertTrue(Money.ZERO.isZero());
        }
    }

    @Nested
    @DisplayName("arithmetic")
    class Arithmetic {

        @Test
        @DisplayName("addition is exact where a double would drift (C-01)")
        void additionIsExact() {
            final Money sum = Money.of(new BigDecimal("0.10"))
                .plus(Money.of(new BigDecimal("0.20")));
            assertEquals("0.30", sum.toPlainString());
        }

        @Test
        @DisplayName("subtraction that would go below zero is rejected")
        void subtractionCannotGoNegative() {
            final Money ten = Money.of(new BigDecimal("10.00"));
            final Money twenty = Money.of(new BigDecimal("20.00"));
            assertThrows(InvalidMoneyException.class, () -> ten.minus(twenty));
        }

        @Test
        @DisplayName("subtraction to exactly zero is allowed")
        void subtractionToZeroIsAllowed() {
            final Money ten = Money.of(new BigDecimal("10.00"));
            assertTrue(ten.minus(ten).isZero());
        }

        @Test
        @DisplayName("a percentage is rounded HALF_EVEN to scale 2 (BR-15)")
        void percentageRoundsHalfEven() {
            // 0.05% of 1000.00 = 0.50
            final Money penalty = Money.of(new BigDecimal("1000.00"))
                .percentage(new BigDecimal("0.05"));
            assertEquals("0.50", penalty.toPlainString());
        }

        @Test
        @DisplayName("DEF-042: a negative percentage is refused, so no negative amount is made (BR-43)")
        void negativePercentageIsRefused() {
            final Money thousand = Money.of(new BigDecimal("1000.00"));
            assertThrows(InvalidMoneyException.class,
                () -> thousand.percentage(new BigDecimal("-5")));
        }
    }

    @Nested
    @DisplayName("comparison")
    class Comparison {

        @Test
        @DisplayName("values of equal amount but different scale compare equal (C-02)")
        void comparesByValueNotScale() {
            final Money a = Money.of(new BigDecimal("2.5"));
            final Money b = Money.of(new BigDecimal("2.50"));
            assertEquals(0, a.compareTo(b));
            assertEquals(a, b);
        }

        @Test
        @DisplayName("isGreaterThan orders correctly")
        void ordersCorrectly() {
            final Money small = Money.of(new BigDecimal("1.00"));
            final Money large = Money.of(new BigDecimal("1.01"));
            assertTrue(large.isGreaterThan(small));
            assertFalse(small.isGreaterThan(large));
        }
    }
}
