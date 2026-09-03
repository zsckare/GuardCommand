package com.modules.billing.invoice

/**
 * Status of one invoice-generation batch.
 */
enum class InvoiceRunStatus {
    GENERATING,
    COMPLETED,
    FAILED,
}

/**
 * Lifecycle of an invoice document.
 *
 * DRAFT invoices may still be reviewed/voided. FINALIZED invoices represent a
 * closed financial snapshot. VOID keeps the historical document without making
 * it active for billing purposes.
 */
enum class InvoiceStatus {
    DRAFT,
    FINALIZED,
    VOID,
}

/**
 * Financial line classifications stored on an invoice.
 */
enum class InvoiceLineType {
    REGULAR,
    OVERTIME,
    DOUBLE_TIME,
    HOLIDAY,
    ADDITIONAL_ITEM,
    MANUAL,
}

/**
 * Audit source for an invoice line.
 *
 * Labor lines are associated to invoice_shift_id, while Additional Items can
 * keep their original Contract Additional Item id through this source pair.
 */
enum class InvoiceLineSourceType {
    CONTRACT_ADDITIONAL_ITEM,
    MANUAL,
}
