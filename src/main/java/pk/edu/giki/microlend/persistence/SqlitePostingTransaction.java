package pk.edu.giki.microlend.persistence;

import java.sql.SQLException;
import java.util.Objects;
import java.util.function.Supplier;
import pk.edu.giki.microlend.ledger.PostingTransaction;

/**
 * The SQLite implementation of {@link PostingTransaction} (DEF-022, DEF-011, CAPA-004).
 *
 * <p>Each posting runs in one {@code BEGIN IMMEDIATE} transaction on one connection.
 * The loan and ledger repositories built on the same {@link SqliteDatabase} join it,
 * so the loan read, the ledger lines and the loan save commit or roll back together,
 * and a second process posting to the same loan waits for the write lock (up to the
 * busy timeout) instead of saving a balance computed from a stale read.</p>
 */
public final class SqlitePostingTransaction implements PostingTransaction {

    private final SqliteDatabase database;

    /**
     * Creates the transaction for a database.
     *
     * @param database the database the posting's repositories use
     * @throws NullPointerException if the database is null
     */
    public SqlitePostingTransaction(final SqliteDatabase database) {
        this.database = Objects.requireNonNull(database, "database is required");
    }

    @Override
    public <T> T run(final Supplier<T> work) {
        Objects.requireNonNull(work, "work is required");
        try {
            return database.write(connection -> work.get());
        } catch (SQLException e) {
            throw new PersistenceException("the posting transaction could not be completed;"
                + " nothing was written", e);
        }
    }
}
