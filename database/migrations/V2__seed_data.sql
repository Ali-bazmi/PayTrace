USE [paytracedb];
GO

-- ════════════════════════════════════════════════════════
--  FIX MISSING COLUMNS (safe to run multiple times)
-- ════════════════════════════════════════════════════════
IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_NAME = 'reconciliation_matches' AND COLUMN_NAME = 'run_id')
ALTER TABLE reconciliation_matches ADD run_id NVARCHAR(36) NULL;

IF NOT EXISTS (
    SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
    WHERE TABLE_NAME = 'reconciliation_matches' AND COLUMN_NAME = 'source')
ALTER TABLE reconciliation_matches ADD source NVARCHAR(100) NULL;
GO

-- ════════════════════════════════════════════════════════
--  WIPE — clears all data, keeps schema intact
-- ════════════════════════════════════════════════════════
DELETE FROM service_quotes;
DELETE FROM services;
DELETE FROM reports;
DELETE FROM payment_allocations;
DELETE FROM reconciliation_matches;
DELETE FROM reconciliation_runs;
DELETE FROM payments;
DELETE FROM invoices;
DELETE FROM import_sessions;
DELETE FROM notifications;
DELETE FROM connection_requests;
DELETE FROM user_connections;
DELETE FROM audit_entries;
DELETE FROM sessions;
DELETE FROM alerts;
DELETE FROM command_history;
DELETE FROM vendors;
DELETE FROM users;
GO

-- ════════════════════════════════════════════════════════
--  SEED BLOCK  (single batch — all variables in scope)
-- ════════════════════════════════════════════════════════
DECLARE @pwd NVARCHAR(255) = '$2a$10$.Kz.NP1lmCoGSSIrPQHn4ems9AH7DflCq7SyCNz7gdBkHHNeAa3PW';

-- IDs — each declared exactly once
DECLARE @adminId     UNIQUEIDENTIFIER = NEWID();
DECLARE @adminId2    UNIQUEIDENTIFIER = NEWID();
DECLARE @hatAdminId  UNIQUEIDENTIFIER = NEWID();
DECLARE @hatVendorId UNIQUEIDENTIFIER = NEWID();

DECLARE @uFullId    UNIQUEIDENTIFIER = NEWID();
DECLARE @uPartialId UNIQUEIDENTIFIER = NEWID();
DECLARE @uLateId    UNIQUEIDENTIFIER = NEWID();
DECLARE @uOverId    UNIQUEIDENTIFIER = NEWID();
DECLARE @uUnpaidId  UNIQUEIDENTIFIER = NEWID();

-- ════════════════════════════════════════════════════════
--  ADMINS + HAT VENDOR
-- ════════════════════════════════════════════════════════
INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@adminId, 'System Admin', 'global.superai@gmail.com', @pwd, 'ADMIN');

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@adminId2, 'Admin', 'i240717@isb.nu.edu.pk', @pwd, 'ADMIN');

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@hatAdminId, 'HAT Administrator', 'dev.paytrace@gmail.com', @pwd, 'ADMINISTRATOR');

INSERT INTO vendors (vendor_id, vendor_name, vendor_email, vendor_address,
                     access_code, account_number, administrator_id)
VALUES (@hatVendorId, 'HAT', 'dev.paytrace@gmail.com', 'Karachi, Pakistan',
        '5050', 'ACC-9999000099', @hatAdminId);

-- ════════════════════════════════════════════════════════
--  5 NAMED TEST USERS
-- ════════════════════════════════════════════════════════
INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@uFullId,    'Hassaan (Full Pay)',    'mhassaan890638@gmail.com',           @pwd, 'USER');

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@uPartialId, 'Hassaan (Partial Pay)', 'muhammadhassaanulmustafa@gmail.com', @pwd, 'USER');

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@uLateId,    'Late Payer',            'i240623@isb.nu.edu.pk',              @pwd, 'USER');

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@uOverId,    'Overpayer',             'i240584@isb.nu.edu.pk',              @pwd, 'USER');

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@uUnpaidId,  'Taha (Unpaid)',         'tahatasleem7@gmail.com',             @pwd, 'USER');

-- ════════════════════════════════════════════════════════
--  USER CONNECTIONS (5 named users → HAT vendor)
-- ════════════════════════════════════════════════════════
INSERT INTO user_connections (user_id, target_type, target_id, access_code, user_account_number)
VALUES (@uFullId,    'VENDOR', @hatVendorId, '5050', 'USR-FULL-1001');

INSERT INTO user_connections (user_id, target_type, target_id, access_code, user_account_number)
VALUES (@uPartialId, 'VENDOR', @hatVendorId, '5050', 'USR-PART-1002');

INSERT INTO user_connections (user_id, target_type, target_id, access_code, user_account_number)
VALUES (@uLateId,    'VENDOR', @hatVendorId, '5050', 'USR-LATE-1003');

INSERT INTO user_connections (user_id, target_type, target_id, access_code, user_account_number)
VALUES (@uOverId,    'VENDOR', @hatVendorId, '5050', 'USR-OVER-1004');

INSERT INTO user_connections (user_id, target_type, target_id, access_code, user_account_number)
VALUES (@uUnpaidId,  'VENDOR', @hatVendorId, '5050', 'USR-UNPAID-1005');

-- ════════════════════════════════════════════════════════
--  CASE 1 — FULLY PAID
-- ════════════════════════════════════════════════════════
INSERT INTO invoices (invoice_number, owner_type, owner_id, user_id,
                      counterparty, description, amount_due, remaining_balance,
                      status, due_date, created_at)
VALUES ('INV-2026-FULL', 'VENDOR', @hatVendorId, @uFullId,
        'Hassaan', 'Premium consultancy package',
        5000.00, 5000.00, 'APPROVED',
        DATEADD(DAY, 14, GETDATE()),
        DATEADD(DAY, -2, GETDATE()));

INSERT INTO payments (transaction_id, owner_type, owner_id, counterparty,
                      normalized_party, sender_account, amount_paid,
                      unallocated_amount, payment_date, status)
VALUES ('PTR-FULL-001', 'VENDOR', @hatVendorId, 'Hassaan',
        'hassaan', 'USR-FULL-1001', 5000.00, 5000.00,
        CAST(GETDATE() AS DATE), 'UNMATCHED');

-- ════════════════════════════════════════════════════════
--  CASE 2 — PARTIAL PAY
-- ════════════════════════════════════════════════════════
INSERT INTO invoices (invoice_number, owner_type, owner_id, user_id,
                      counterparty, description, amount_due, remaining_balance,
                      status, due_date, created_at)
VALUES ('INV-2026-PART', 'VENDOR', @hatVendorId, @uPartialId,
        'Hassaan (Partial)', 'Quarterly retainer fee',
        8000.00, 8000.00, 'APPROVED',
        DATEADD(DAY, 21, GETDATE()),
        DATEADD(DAY, -3, GETDATE()));

INSERT INTO payments (transaction_id, owner_type, owner_id, counterparty,
                      normalized_party, sender_account, amount_paid,
                      unallocated_amount, payment_date, status)
VALUES ('PTR-PART-002', 'VENDOR', @hatVendorId, 'Hassaan (Partial)',
        'hassaan partial', 'USR-PART-1002', 3000.00, 3000.00,
        CAST(GETDATE() AS DATE), 'UNMATCHED');

-- ════════════════════════════════════════════════════════
--  CASE 3 — LATE PAY (30 days old → outside 7-day tolerance)
-- ════════════════════════════════════════════════════════
INSERT INTO invoices (invoice_number, owner_type, owner_id, user_id,
                      counterparty, description, amount_due, remaining_balance,
                      status, due_date, created_at)
VALUES ('INV-2026-LATE', 'VENDOR', @hatVendorId, @uLateId,
        'Late Payer', 'Standard service (paid late)',
        4500.00, 4500.00, 'APPROVED',
        DATEADD(DAY,  5, GETDATE()),
        DATEADD(DAY, -30, GETDATE()));

INSERT INTO payments (transaction_id, owner_type, owner_id, counterparty,
                      normalized_party, sender_account, amount_paid,
                      unallocated_amount, payment_date, status)
VALUES ('PTR-LATE-003', 'VENDOR', @hatVendorId, 'Late Payer',
        'late payer', 'USR-LATE-1003', 4500.00, 4500.00,
        CAST(GETDATE() AS DATE), 'UNMATCHED');

-- ════════════════════════════════════════════════════════
--  CASE 4 — OVERPAYMENT (7,500 paid on 6,000 invoice → 1,500 excess)
-- ════════════════════════════════════════════════════════
INSERT INTO invoices (invoice_number, owner_type, owner_id, user_id,
                      counterparty, description, amount_due, remaining_balance,
                      status, due_date, created_at)
VALUES ('INV-2026-OVER', 'VENDOR', @hatVendorId, @uOverId,
        'Overpayer', 'Mid-tier subscription',
        6000.00, 6000.00, 'APPROVED',
        DATEADD(DAY, 10, GETDATE()),
        DATEADD(DAY, -1, GETDATE()));

INSERT INTO payments (transaction_id, owner_type, owner_id, counterparty,
                      normalized_party, sender_account, amount_paid,
                      unallocated_amount, payment_date, status)
VALUES ('PTR-OVER-004', 'VENDOR', @hatVendorId, 'Overpayer',
        'overpayer', 'USR-OVER-1004', 7500.00, 7500.00,
        CAST(GETDATE() AS DATE), 'UNMATCHED');

-- ════════════════════════════════════════════════════════
--  CASE 5 — UNPAID (no payment record)
-- ════════════════════════════════════════════════════════
INSERT INTO invoices (invoice_number, owner_type, owner_id, user_id,
                      counterparty, description, amount_due, remaining_balance,
                      status, due_date, created_at)
VALUES ('INV-2026-UNPAID', 'VENDOR', @hatVendorId, @uUnpaidId,
        'Taha', 'Service awaiting payment',
        2500.00, 2500.00, 'APPROVED',
        DATEADD(DAY, 7, GETDATE()),
        DATEADD(DAY, -1, GETDATE()));

-- ════════════════════════════════════════════════════════
--  20 RANDOM USERS  (loop-scoped vars declared outside)
-- ════════════════════════════════════════════════════════
DECLARE @i        INT             = 1;
DECLARE @rndUserId UNIQUEIDENTIFIER;
DECLARE @rndEmail  NVARCHAR(150);
DECLARE @rndAcct   NVARCHAR(50);
DECLARE @invAmt    DECIMAL(18,2);   -- declared ONCE, outside the loop

WHILE @i <= 20
BEGIN
    SET @rndUserId = NEWID();
    SET @rndEmail  = 'random' + RIGHT('00' + CAST(@i AS NVARCHAR(2)), 2) + '@paytrace.com';
    SET @rndAcct   = 'USR-RND-' + RIGHT('0000' + CAST(2000 + @i AS NVARCHAR(4)), 4);
    SET @invAmt    = 1000 + (@i * 100);

INSERT INTO users (user_id, full_name, email, password_hash, account_type)
VALUES (@rndUserId,
        'Random User ' + CAST(@i AS NVARCHAR(2)),
        @rndEmail, @pwd, 'USER');

INSERT INTO user_connections (user_id, target_type, target_id, access_code, user_account_number)
VALUES (@rndUserId, 'VENDOR', @hatVendorId, '5050', @rndAcct);

INSERT INTO invoices (invoice_number, owner_type, owner_id, user_id,
                      counterparty, description, amount_due, remaining_balance,
                      status, due_date, created_at)
VALUES ('INV-2026-R' + RIGHT('00' + CAST(@i AS NVARCHAR(2)), 2),
        'VENDOR', @hatVendorId, @rndUserId,
        'Random User ' + CAST(@i AS NVARCHAR(2)),
        'Service package ' + CAST(@i AS NVARCHAR(2)),
        @invAmt, @invAmt, 'APPROVED',
        DATEADD(DAY, 30, GETDATE()),
        DATEADD(DAY, -2, GETDATE()));

INSERT INTO payments (transaction_id, owner_type, owner_id, counterparty,
                      normalized_party, sender_account, amount_paid,
                      unallocated_amount, payment_date, status)
VALUES ('PTR-RND-' + RIGHT('00' + CAST(@i AS NVARCHAR(2)), 2),
        'VENDOR', @hatVendorId,
        'Random User ' + CAST(@i AS NVARCHAR(2)),
        'random user '  + CAST(@i AS NVARCHAR(2)),
        @rndAcct, @invAmt, @invAmt,
        CAST(GETDATE() AS DATE), 'UNMATCHED');

SET @i = @i + 1;
END
GO

-- ════════════════════════════════════════════════════════
--  SUMMARY
-- ════════════════════════════════════════════════════════
PRINT '════════════════════════════════════════════════════════';
PRINT '  PayTrace seed loaded';
PRINT '════════════════════════════════════════════════════════';
PRINT '  ALL passwords are: 12345678';
PRINT '────────────────────────────────────────────────────────';
PRINT '  ADMIN          → global.superai@gmail.com';
PRINT '  ADMIN          → i240717@isb.nu.edu.pk';
PRINT '  HAT ADMIN      → dev.paytrace@gmail.com  (code: 5050)';
PRINT '  Vendor account → ACC-9999000099';
PRINT '────────────────────────────────────────────────────────';
PRINT '  TEST USERS (login + code 5050):';
PRINT '   Hassaan (Full)    → mhassaan890638@gmail.com';
PRINT '   Hassaan (Partial) → muhammadhassaanulmustafa@gmail.com';
PRINT '   Late Payer        → i240623@isb.nu.edu.pk';
PRINT '   Overpayer         → i240584@isb.nu.edu.pk';
PRINT '   Unpaid            → tahatasleem7@gmail.com';
PRINT '   Random users      → random01..random20@paytrace.com';
PRINT '════════════════════════════════════════════════════════';
PRINT '  Total: 27 users + 25 invoices + 24 payments';
PRINT '════════════════════════════════════════════════════════';
GO

-- ════════════════════════════════════════════════════════
--  VERIFY
-- ════════════════════════════════════════════════════════
SELECT 'users'            AS [table], COUNT(*) AS [count] FROM users
UNION ALL SELECT 'vendors',           COUNT(*) FROM vendors
          UNION ALL SELECT 'user_connections',  COUNT(*) FROM user_connections
          UNION ALL SELECT 'invoices',          COUNT(*) FROM invoices
          UNION ALL SELECT 'payments',          COUNT(*) FROM payments
          UNION ALL SELECT 'reconciliation_matches', COUNT(*) FROM reconciliation_matches;
GO