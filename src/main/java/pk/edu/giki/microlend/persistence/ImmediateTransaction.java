package pk.edu.giki.microlend.persistence;

import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Runs work in one {@code BEGIN IMMEDIATE} transaction on its own connection (M1 section 3.6):
 * the write lock is taken before the first read, so the work never fails on a lock upgrade, and
 * any exception rolls back everything it wrote.
 */
final class ImmediateTransaction {

    /**
     * Work done inside the transaction.
     *
     * @param <T> what the work returns
     */
    @FunctionalInterface
    interface Work<T> {

        /**
         * Does the work.
         *
         * @param connection the connection the transaction is open on
         * @return the result
         * @throws SQLException if a statement fails; the transaction is rolled back
         */
        T run(Connection connection) throws SQLException;
    }

    private ImmediateTransaction() {
    }

    /**
     * Opens a connection, runs the work in one immediate transaction and commits it.
     *
     * @param database the database
     * @param work the work
     * @param <T> what the work returns
     * @return the work's result
     * @throws SQLException if the transaction cannot be opened or committed, or the work fails;
     *     nothing the work wrote is kept
     */
    static <T> T run(final SqliteDatabase database, final Work<T> work) throws SQLException {
        try (Connection connection = database.connect();
             Statement transaction = connection.createStatement()) {
            transaction.execute("BEGIN IMMEDIATE");
            boolean committed = false;
            try {
                final T result = work.run(connection);
                transaction.execute("COMMIT");
                committed = true;
                return result;
            } finally {
                if (!committed) {
                    transaction.execute("ROLLBACK");
                }
            }
        }
    }
}
