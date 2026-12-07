package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import pk.edu.giki.microlend.common.LoanId;
import pk.edu.giki.microlend.delinquency.Classification;
import pk.edu.giki.microlend.delinquency.DailyResultStore;
import pk.edu.giki.microlend.delinquency.DailySnapshot;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.ledger.LoanAccount;

/**
 * SQLite implementation of {@link DailyResultStore} (M1 section 3.6). Each
 * {@link #record} opens its own connection and runs one {@code BEGIN IMMEDIATE}
 * transaction: the snapshot row and the penalty ledger lines commit together or not at
 * all. The write lock is taken before the existence check, so two racing records for the
 * same loan and date cannot both pass it; the {@code UNIQUE (loan_id, business_date)} key
 * is the second line of defence. The loan's status is read again in the same transaction,
 * so a loan closed after the run listed it gets no snapshot and no penalty (DEF-049). A
 * write-off updates the loan row in the same transaction, only if the loan is still active
 * with the balance it was read with (BR-32).
 */
public final class SqliteDailyResultStore implements DailyResultStore {

    private static final String ACTIVE = "SELECT id FROM loan WHERE status = 'ACTIVE' ORDER BY id";
    private static final String LAST = "SELECT business_date, classification"
        + " FROM delinquency_snapshot WHERE loan_id = ? ORDER BY business_date DESC LIMIT 1";
    private static final String EXISTS = "SELECT 1 FROM delinquency_snapshot"
        + " WHERE loan_id = ? AND business_date = ?";
    private static final String STILL_ACTIVE = "SELECT 1 FROM loan WHERE id = ? AND status = 'ACTIVE'";
    private static final String INSERT = "INSERT INTO delinquency_snapshot"
        + " (loan_id, business_date, days_past_due, classification) VALUES (?, ?, ?, ?)";
    private static final String WRITE_OFF = "UPDATE loan SET status = ?, closed_on = ?"
        + " WHERE id = ? AND status = 'ACTIVE' AND outstanding = ?";

    private final SqliteDatabase database;
    private final SqliteLoanRepository loans;

    /**
     * Creates the store.
     *
     * @param database the database to write to
     */
    public SqliteDailyResultStore(final SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "database is required");
        this.loans = new SqliteLoanRepository(database);
    }

    @Override
    public LoanAccount account(final LoanId loanId) {
        return loans.findById(loanId)
            .orElseThrow(() -> new PersistenceException("no loan " + loanId));
    }

    @Override
    public List<LoanId> activeLoans() {
        try (Connection connection = database.connect();
             Statement statement = connection.createStatement();
             ResultSet rows = statement.executeQuery(ACTIVE)) {
            final List<LoanId> loans = new ArrayList<>();
            while (rows.next()) {
                loans.add(LoanId.of(rows.getString(1)));
            }
            return loans;
        } catch (SQLException e) {
            throw new PersistenceException("could not list active loans", e);
        }
    }

    @Override
    public Optional<DailySnapshot> lastSnapshot(final LoanId loanId) {
        try (Connection connection = database.connect();
             PreparedStatement select = connection.prepareStatement(LAST)) {
            select.setString(1, loanId.value());
            try (ResultSet row = select.executeQuery()) {
                return row.next()
                    ? Optional.of(new DailySnapshot(LocalDate.parse(row.getString(1)),
                        Classification.valueOf(row.getString(2))))
                    : Optional.empty();
            }
        } catch (SQLException e) {
            throw new PersistenceException("could not read the last snapshot of " + loanId, e);
        }
    }

    @Override
    public boolean record(final LoanId loanId, final LocalDate businessDate,
                          final int daysPastDue, final Classification classification,
                          final List<LedgerEntry> lines,
                          final Optional<LoanAccount> writeOff) {
        Objects.requireNonNull(lines, "ledger lines are required");
        Objects.requireNonNull(writeOff, "write-off is required (use Optional.empty())");
        try (Connection connection = database.connect();
             Statement transaction = connection.createStatement()) {
            transaction.execute("BEGIN IMMEDIATE");
            boolean committed = false;
            try {
                if (exists(connection, loanId, businessDate) || !stillActive(connection, loanId)) {
                    return false;
                }
                insertSnapshot(connection, loanId, businessDate, daysPastDue, classification);
                for (final LedgerEntry line : lines) {
                    SqliteLedgerRepository.append(connection, line);
                }
                if (writeOff.isPresent()) {
                    saveWriteOff(connection, writeOff.get());
                }
                transaction.execute("COMMIT");
                committed = true;
                return true;
            } finally {
                if (!committed) {
                    transaction.execute("ROLLBACK");
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("could not record end of day " + businessDate
                + " for " + loanId, e);
        }
    }

    private static boolean exists(final Connection connection, final LoanId loanId,
                                  final LocalDate businessDate) throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(EXISTS)) {
            select.setString(1, loanId.value());
            select.setString(2, businessDate.toString());
            try (ResultSet row = select.executeQuery()) {
                return row.next();
            }
        }
    }

    private static boolean stillActive(final Connection connection, final LoanId loanId)
        throws SQLException {
        try (PreparedStatement select = connection.prepareStatement(STILL_ACTIVE)) {
            select.setString(1, loanId.value());
            try (ResultSet row = select.executeQuery()) {
                return row.next();
            }
        }
    }

    private static void saveWriteOff(final Connection connection, final LoanAccount account)
        throws SQLException {
        try (PreparedStatement update = connection.prepareStatement(WRITE_OFF)) {
            update.setString(1, account.status().name());
            update.setString(2, account.closedOn().map(LocalDate::toString).orElse(null));
            update.setString(3, account.id().value());
            update.setLong(4, Paisa.of(account.outstandingPrincipal()));
            if (update.executeUpdate() != 1) {
                throw new PersistenceException("loan " + account.id() + " is no longer active"
                    + " with outstanding " + account.outstandingPrincipal().toPlainString()
                    + "; not written off");
            }
        }
    }

    private static void insertSnapshot(final Connection connection, final LoanId loanId,
                                       final LocalDate businessDate, final int daysPastDue,
                                       final Classification classification) throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(INSERT)) {
            insert.setString(1, loanId.value());
            insert.setString(2, businessDate.toString());
            insert.setInt(3, daysPastDue);
            insert.setString(4, classification.name());
            insert.executeUpdate();
        }
    }
}
