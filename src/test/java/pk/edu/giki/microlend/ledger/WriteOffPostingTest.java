package pk.edu.giki.microlend.ledger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.common.Money;

/**
 * Tests for {@link WriteOffPosting} (contract C-2, T-03): the balanced pair of
 * ledger lines that moves a written-off loan's outstanding principal to the
 * write-off account (BR-23, BR-32).
 */
class WriteOffPostingTest {

    private static final LoanId LOAN = LoanId.of("LN-0042");
    private static final Money OUTSTANDING = Money.of(new BigDecimal("12345.67"));
    private static final LocalDate WRITTEN_OFF_ON = LocalDate.of(2027, 9, 30);
    private static final Instant POSTED = Instant.parse("2027-09-30T18:00:00Z");

    @Test
    @DisplayName("a WRITE_OFF debit balanced by a PRINCIPAL_WRITTEN_OFF credit for the outstanding principal")
    void balancedPair() {
        final LoanAccount writtenOff = LoanAccount.active(LOAN, OUTSTANDING).writeOff(WRITTEN_OFF_ON);

        final List<LedgerEntry> lines = WriteOffPosting.linesFor(writtenOff, POSTED);

        assertEquals(2, lines.size());
        final LedgerEntry debit = lines.get(0);
        final LedgerEntry credit = lines.get(1);
        assertEquals(EntryType.WRITE_OFF, debit.type());
        assertEquals(0, debit.debit().compareTo(OUTSTANDING));
        assertTrue(debit.credit().isZero());
        assertEquals(EntryType.PRINCIPAL_WRITTEN_OFF, credit.type());
        assertEquals(0, credit.credit().compareTo(OUTSTANDING));
        assertTrue(credit.debit().isZero());
        for (final LedgerEntry line : lines) {
            assertEquals(LOAN, line.loanId());
            assertEquals(POSTED, line.postedAt());
        }
    }

    @Test
    @DisplayName("nothing is posted when no principal is outstanding")
    void nothingOutstandingPostsNothing() {
        final LoanAccount writtenOff = LoanAccount.active(LOAN, Money.ZERO).writeOff(WRITTEN_OFF_ON);

        assertEquals(List.of(), WriteOffPosting.linesFor(writtenOff, POSTED));
    }

    @Test
    @DisplayName("only a written-off account can be posted as a write-off")
    void requiresWrittenOffAccount() {
        assertThrows(InvalidLoanAccountException.class,
            () -> WriteOffPosting.linesFor(LoanAccount.active(LOAN, OUTSTANDING), POSTED));
        assertThrows(InvalidLoanAccountException.class, () -> WriteOffPosting.linesFor(
            LoanAccount.active(LOAN, OUTSTANDING).writeOff(WRITTEN_OFF_ON), null));
        assertThrows(InvalidLoanAccountException.class,
            () -> WriteOffPosting.linesFor(null, POSTED));
    }
}
