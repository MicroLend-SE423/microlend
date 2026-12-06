package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import pk.edu.giki.microlend.ledger.EntryType;
import pk.edu.giki.microlend.ledger.LedgerEntry;
import pk.edu.giki.microlend.origination.Borrower;
import pk.edu.giki.microlend.origination.LoanBook;
import pk.edu.giki.microlend.origination.OpenedLoan;

/**
 * SQLite implementation of {@link LoanBook} (I-03, contract C-4).
 *
 * <p>Opening a loan writes, in one {@code BEGIN IMMEDIATE} transaction: the customer (kept as
 * first recorded if already known), the loan with its own rate, its instalments, and the
 * balanced disbursement pair, debit {@code PRINCIPAL_DISBURSEMENT} and credit
 * {@code DISBURSEMENT_PAYOUT} (BR-23). Any failure rolls all of it back, so a loan never
 * exists without its schedule or its disbursement.</p>
 */
public final class SqliteLoanBook implements LoanBook {

    private static final String CUSTOMER = "INSERT INTO customer (id, full_name, date_of_birth,"
        + " monthly_income) VALUES (?, ?, ?, ?) ON CONFLICT (id) DO NOTHING";
    private static final String LOAN = "INSERT INTO loan (id, customer_id, product_code,"
        + " principal, outstanding, status, risk_grade, disbursed_on, annual_rate_bp)"
        + " VALUES (?, ?, ?, ?, ?, 'ACTIVE', ?, ?, ?)";

    private final SqliteDatabase database;
    private final Clock clock;

    /**
     * Creates the loan book.
     *
     * @param database the database to write to
     * @param clock source of the disbursement posting time
     * @throws NullPointerException if an argument is null
     */
    public SqliteLoanBook(final SqliteDatabase database, final Clock clock) {
        this.database = Objects.requireNonNull(database, "database is required");
        this.clock = Objects.requireNonNull(clock, "clock is required");
    }

    @Override
    public void open(final OpenedLoan loan) {
        Objects.requireNonNull(loan, "loan is required");
        try (Connection connection = database.connect();
             Statement transaction = connection.createStatement()) {
            transaction.execute("BEGIN IMMEDIATE");
            boolean committed = false;
            try {
                insertCustomer(connection, loan.borrower());
                insertLoan(connection, loan);
                SqliteScheduleRepository.insertAll(connection, loan.id(), loan.schedule());
                final Instant postedAt = clock.instant();
                SqliteLedgerRepository.append(connection, LedgerEntry.debit(loan.id(),
                    EntryType.PRINCIPAL_DISBURSEMENT, loan.principal(), postedAt));
                SqliteLedgerRepository.append(connection, LedgerEntry.credit(loan.id(),
                    EntryType.DISBURSEMENT_PAYOUT, loan.principal(), postedAt));
                transaction.execute("COMMIT");
                committed = true;
            } finally {
                if (!committed) {
                    transaction.execute("ROLLBACK");
                }
            }
        } catch (SQLException e) {
            throw new PersistenceException("could not open loan " + loan.id(), e);
        }
    }

    private static void insertCustomer(final Connection connection, final Borrower borrower)
        throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(CUSTOMER)) {
            insert.setString(1, borrower.customerId());
            insert.setString(2, borrower.fullName());
            insert.setString(3, borrower.dateOfBirth().toString());
            insert.setLong(4, Paisa.of(borrower.monthlyIncome()));
            insert.executeUpdate();
        }
    }

    private static void insertLoan(final Connection connection, final OpenedLoan loan)
        throws SQLException {
        try (PreparedStatement insert = connection.prepareStatement(LOAN)) {
            insert.setString(1, loan.id().value());
            insert.setString(2, loan.borrower().customerId());
            insert.setString(3, loan.productCode());
            insert.setLong(4, Paisa.of(loan.principal()));
            insert.setLong(5, Paisa.of(loan.principal()));
            insert.setString(6, loan.grade().name());
            insert.setString(7, loan.disbursedOn().toString());
            insert.setInt(8, loan.annualRateBp());
            insert.executeUpdate();
        }
    }
}
