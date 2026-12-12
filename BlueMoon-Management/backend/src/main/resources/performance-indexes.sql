-- MySQL upgrade for existing volumes. Safe to run again at application startup.
SET @index_ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='payments' AND index_name='idx_payments_date_id')=0, 'CREATE INDEX idx_payments_date_id ON payments(payment_date,id)', 'SELECT 1');
PREPARE index_statement FROM @index_ddl;
EXECUTE index_statement;
DEALLOCATE PREPARE index_statement;
SET @index_ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='payments' AND index_name='idx_payments_record_date_id')=0, 'CREATE INDEX idx_payments_record_date_id ON payments(fee_record_id,payment_date,id)', 'SELECT 1');
PREPARE index_statement FROM @index_ddl;
EXECUTE index_statement;
DEALLOCATE PREPARE index_statement;
SET @index_ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='fee_campaigns' AND index_name='idx_campaigns_period')=0, 'CREATE INDEX idx_campaigns_period ON fee_campaigns(billing_year,billing_month,id)', 'SELECT 1');
PREPARE index_statement FROM @index_ddl;
EXECUTE index_statement;
DEALLOCATE PREPARE index_statement;
SET @index_ddl = IF((SELECT COUNT(*) FROM information_schema.statistics WHERE table_schema=DATABASE() AND table_name='fee_campaigns' AND index_name='idx_campaigns_created')=0, 'CREATE INDEX idx_campaigns_created ON fee_campaigns(created_at,id)', 'SELECT 1');
PREPARE index_statement FROM @index_ddl;
EXECUTE index_statement;
DEALLOCATE PREPARE index_statement;
