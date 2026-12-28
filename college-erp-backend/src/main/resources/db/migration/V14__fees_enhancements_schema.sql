ALTER TABLE student_fee_dues
    ADD COLUMN IF NOT EXISTS discount_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS scholarship_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS late_fee_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS installment_plan VARCHAR(30) NOT NULL DEFAULT 'FULL',
    ADD COLUMN IF NOT EXISTS discount_reason VARCHAR(255);

ALTER TABLE fee_payments
    ADD COLUMN IF NOT EXISTS idempotency_key VARCHAR(100),
    ADD COLUMN IF NOT EXISTS verified_status VARCHAR(30) NOT NULL DEFAULT 'VERIFIED',
    ADD COLUMN IF NOT EXISTS refund_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    ADD COLUMN IF NOT EXISTS refund_reason VARCHAR(255),
    ADD COLUMN IF NOT EXISTS refunded_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS installment_number INT;

CREATE UNIQUE INDEX IF NOT EXISTS uq_fee_payments_idempotency
    ON fee_payments(student_fee_due_id, idempotency_key)
    WHERE idempotency_key IS NOT NULL AND is_deleted = FALSE;

CREATE TABLE IF NOT EXISTS fee_installments (
    id BIGSERIAL PRIMARY KEY,
    public_id UUID NOT NULL DEFAULT gen_random_uuid() UNIQUE,
    tenant_id VARCHAR(50) DEFAULT 'default',
    student_fee_due_id BIGINT NOT NULL REFERENCES student_fee_dues(id) ON DELETE CASCADE,
    installment_number INT NOT NULL,
    amount NUMERIC(12, 2) NOT NULL,
    paid_amount NUMERIC(12, 2) NOT NULL DEFAULT 0.00,
    due_date DATE NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) DEFAULT 'system',
    updated_by VARCHAR(100) DEFAULT 'system',
    is_deleted BOOLEAN NOT NULL DEFAULT FALSE,
    CONSTRAINT uq_fee_installment_due_num UNIQUE (student_fee_due_id, installment_number)
);

CREATE INDEX IF NOT EXISTS idx_fee_installments_due ON fee_installments(student_fee_due_id);
