package pk.edu.giki.microlend.ledger.importing;

import java.io.IOException;
import java.io.Reader;
import java.util.Map;
import java.util.TreeSet;

/**
 * The supported banks, each with the Adapter that reads its statement format (FR-20).
 *
 * <p>Supporting another bank is one Adapter class and one entry in this table; the import job,
 * the posting chain and the composition root do not change (open/closed principle).</p>
 */
public final class StatementAdapters {

    /** Opens one bank's statement; each Adapter's constructor has this shape. */
    @FunctionalInterface
    private interface Opener {
        RepaymentSource open(Reader statement, String sourceName) throws IOException;
    }

    private static final Map<String, Opener> BY_BANK = Map.of(
        "HBL", HblStatementAdapter::new,
        "MCB", McbStatementAdapter::new);

    private StatementAdapters() {
    }

    /**
     * Opens a statement with its bank's Adapter.
     *
     * @param bank the bank's code, for example {@code HBL}
     * @param statement the statement text; the caller closes it
     * @param sourceName the file name, quoted in any error
     * @return the statement as a source of repayment commands
     * @throws IOException if the statement cannot be read
     * @throws InvalidStatementException if no Adapter exists for the bank, or the header is
     *     malformed
     */
    public static RepaymentSource open(final String bank, final Reader statement,
                                       final String sourceName) throws IOException {
        final Opener opener = bank == null ? null : BY_BANK.get(bank);
        if (opener == null) {
            throw new InvalidStatementException(sourceName, 1, "no statement adapter for bank '"
                + bank + "'; expected " + String.join(" or ", new TreeSet<>(BY_BANK.keySet())));
        }
        return opener.open(statement, sourceName);
    }
}
