package pk.edu.giki.microlend.ledger;

/**
 * The kind of money movement a {@link LedgerEntry} records.
 *
 * <p>The repayment types mirror the allocation waterfall of BR-18
 * (penalty, fees, interest, principal); the remaining types are the
 * movements the end-of-day engine and the correction service write.</p>
 */
public enum EntryType {

    /** Principal paid out to the borrower at disbursement. */
    PRINCIPAL_DISBURSEMENT,

    /**
     * Cash paid out at disbursement: the credit leg that balances
     * {@link #PRINCIPAL_DISBURSEMENT} (BR-23, contract C-4, schema version 3).
     */
    DISBURSEMENT_PAYOUT,

    /** Penalty charged by the end-of-day engine (BR-27): the debit leg of an accrual. */
    PENALTY_ACCRUAL,

    /**
     * Penalty income earned: the credit leg that balances {@link #PENALTY_ACCRUAL}
     * (BR-23, team decision D-04, schema version 2).
     */
    PENALTY_INCOME,

    /**
     * Money received from the borrower: the debit leg of a repayment posting,
     * balanced by the repayment and advance-credit credits (BR-23).
     */
    PAYMENT_RECEIVED,

    /** Repayment applied to outstanding penalty. */
    PENALTY_REPAYMENT,

    /** Repayment applied to fees; always zero at M1 (BR-18). */
    FEE_REPAYMENT,

    /** Repayment applied to interest. */
    INTEREST_REPAYMENT,

    /** Repayment applied to principal. */
    PRINCIPAL_REPAYMENT,

    /** Overpayment held against future instalments (BR-21). */
    ADVANCE_CREDIT,

    /** Interest rebated on early settlement (BR-22): the debit leg, interest given up. */
    INTEREST_REBATE,

    /**
     * The rebate owed back to the borrower: the credit leg that balances
     * {@link #INTEREST_REBATE} (BR-22, BR-23, DEF-013, schema version 5).
     */
    REBATE_REFUND_DUE,

    /** Outstanding principal moved to the write-off account (BR-32): the debit leg. */
    WRITE_OFF,

    /**
     * Principal no longer owed by the borrower once written off: the credit leg that
     * balances {@link #WRITE_OFF} (BR-23, BR-32, contract C-2, schema version 4).
     */
    PRINCIPAL_WRITTEN_OFF,

    /** Compensating entry that reverses an earlier entry (BR-24). */
    REVERSAL
}
