package pk.edu.giki.microlend.ledger.importing;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * The audit line written for each imported statement file (FR-31, import half): which bank
 * and file, when, and what came of it. Teller postings are audited per posting
 * ({@code ledger.AuditRecord}, naming the operator); an import is audited per file, because
 * its rows come from the bank's statement rather than from an operator.
 *
 * @param bank the bank name given with the file, as given (null if none was)
 * @param sourceName the file name
 * @param at when the import finished or was refused
 * @param outcome {@code posted N; duplicates refused: ...} or {@code refused: <reason>}
 */
public record ImportAuditLine(String bank, String sourceName, Instant at, String outcome) {

    /**
     * Checks the time and the outcome are present.
     *
     * @throws NullPointerException if {@code at} or {@code outcome} is null
     */
    public ImportAuditLine {
        Objects.requireNonNull(at, "time is required");
        Objects.requireNonNull(outcome, "outcome is required");
    }

    /**
     * Words the outcome of a completed import: how many rows were posted and which bank
     * references were refused as duplicates (BR-25).
     *
     * @param report the import's report
     * @return for example {@code posted 2; duplicates refused: none}
     */
    public static String completed(final ImportReport report) {
        final List<String> duplicates = report.duplicateReferences();
        return "posted " + report.posted() + "; duplicates refused: "
            + (duplicates.isEmpty() ? "none" : String.join(", ", duplicates));
    }
}
