package pk.edu.giki.microlend;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import pk.edu.giki.microlend.delinquency.EodReport;
import pk.edu.giki.microlend.persistence.SqliteDatabase;

/**
 * QR-01: an end-of-day run over 10,000 loans completes within 20 seconds on the engine's four
 * threads, as the median of five runs, and no run takes more than 25 seconds.
 *
 * <p>The loans are processed through the production wiring ({@link CompositionRoot#production})
 * on one SQLite file. Every loan is overdue, so every task writes a snapshot and a penalty pair:
 * the heaviest write load a run can have. The five runs are five consecutive business dates,
 * so each processes every loan. Tagged {@code qr-evidence}: run by {@code ./gradlew qrEvidence},
 * not by {@code build}.</p>
 */
@Tag("qr-evidence")
class EndOfDayPerformanceTest {

    private static final int LOANS = 10_000;
    private static final int INSTALMENTS = 12;
    private static final int RUNS = 5;
    private static final Duration MEDIAN_LIMIT = Duration.ofSeconds(20);
    private static final Duration RUN_LIMIT = Duration.ofSeconds(25);
    private static final LocalDate DISBURSED = LocalDate.of(2026, 10, 1);
    private static final LocalDate FIRST_RUN = LocalDate.of(2027, 3, 11);

    @TempDir
    private Path dir;

    private static void seed(final SqliteDatabase database) throws SQLException {
        try (Connection connection = database.connect()) {
            connection.setAutoCommit(false);
            try (Statement statement = connection.createStatement()) {
                statement.executeUpdate("INSERT INTO customer (id, full_name, date_of_birth,"
                    + " monthly_income) VALUES ('C-1', 'Test Borrower', '1990-01-15', 6000000)");
                statement.executeUpdate("INSERT INTO loan_product (code, product_type,"
                    + " annual_rate_bp, min_amount, max_amount, min_tenure_months,"
                    + " max_tenure_months) VALUES ('FLAT', 'FLAT_RATE', 2400, 1000000, 50000000,"
                    + " 3, 24)");
            }
            try (PreparedStatement loan = connection.prepareStatement("INSERT INTO loan (id,"
                     + " customer_id, product_code, principal, outstanding, status, risk_grade,"
                     + " disbursed_on) VALUES (?, 'C-1', 'FLAT', 6000000, 6000000, 'ACTIVE', 'A',"
                     + " '" + DISBURSED + "')");
                 PreparedStatement instalment = connection.prepareStatement("INSERT INTO"
                     + " instalment (loan_id, sequence, due_date, principal, interest)"
                     + " VALUES (?, ?, ?, 500000, 100000)")) {
                for (int i = 1; i <= LOANS; i++) {
                    final String id = "LN-" + i;
                    loan.setString(1, id);
                    loan.addBatch();
                    for (int n = 1; n <= INSTALMENTS; n++) {
                        instalment.setString(1, id);
                        instalment.setInt(2, n);
                        instalment.setString(3, DISBURSED.plusMonths(n).toString());
                        instalment.addBatch();
                    }
                }
                loan.executeBatch();
                instalment.executeBatch();
            }
            connection.commit();
        }
    }

    @Test
    @DisplayName("QR-01: end of day over 10,000 loans, median of 5 runs within 20 s, none over 25 s")
    void tenThousandLoans() throws SQLException {
        final SqliteDatabase database = new SqliteDatabase("jdbc:sqlite:" + dir.resolve("qr01.db"));
        seed(database);
        final CompositionRoot root = CompositionRoot.production(database, () -> "eod");

        final List<Duration> runs = new ArrayList<>();
        final List<Map<?, String>> failures = new ArrayList<>();
        int recorded = 0;
        for (int run = 0; run < RUNS; run++) {
            final long start = System.nanoTime();
            final EodReport report = root.endOfDayEngine().run(FIRST_RUN.plusDays(run));
            runs.add(Duration.ofNanos(System.nanoTime() - start));
            failures.add(report.failures());
            recorded += report.recorded();
        }

        final List<Duration> sorted = runs.stream().sorted().toList();
        final Duration median = sorted.get(RUNS / 2);
        final Duration slowest = sorted.get(RUNS - 1);
        System.out.println("QR-01 runs (ms): " + runs.stream().map(Duration::toMillis).toList()
            + "; median " + median.toMillis() + " ms; slowest " + slowest.toMillis() + " ms;"
            + " failed tasks per run " + failures.stream().map(Map::size).toList() + "; "
            + Runtime.getRuntime().availableProcessors() + " processors");
        assertTrue(failures.stream().allMatch(Map::isEmpty), "failed tasks: " + failures);
        assertEquals(LOANS * RUNS, recorded);
        assertTrue(median.compareTo(MEDIAN_LIMIT) <= 0, "median " + median + " exceeds 20 s");
        assertTrue(slowest.compareTo(RUN_LIMIT) <= 0, "slowest run " + slowest + " exceeds 25 s");
    }
}
