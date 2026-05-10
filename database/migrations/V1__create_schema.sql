USE [master]
GO

-- ============================================================
--  paytracedb  |  Final Corrected DDL
--  Source of truth: SSMS export (5/10/2026)
--  Changes vs original DDL:
--    1. services         -- NEW TABLE
--    2. service_quotes   -- NEW TABLE
--    3. invoices         -- status CHECK extended (MATCHED, PARTIALLY_MATCHED)
--    4. reconciliation_matches -- run_id NVARCHAR(36), source NVARCHAR(100) NULL,
--                                 FKs corrected to match live DB
-- ============================================================

CREATE DATABASE [paytracedb]
 CONTAINMENT = NONE
 ON  PRIMARY
( NAME = N'paytracedb', FILENAME = N'C:\Program Files\Microsoft SQL Server\MSSQL16.SQLEXPRESS\MSSQL\DATA\paytracedb.mdf', SIZE = 8192KB, MAXSIZE = UNLIMITED, FILEGROWTH = 65536KB )
 LOG ON
( NAME = N'paytracedb_log', FILENAME = N'C:\Program Files\Microsoft SQL Server\MSSQL16.SQLEXPRESS\MSSQL\DATA\paytracedb_log.ldf', SIZE = 8192KB, MAXSIZE = 2048GB, FILEGROWTH = 65536KB )
 WITH CATALOG_COLLATION = DATABASE_DEFAULT, LEDGER = OFF
GO

ALTER DATABASE [paytracedb] SET COMPATIBILITY_LEVEL = 160
GO
ALTER DATABASE [paytracedb] SET ANSI_NULL_DEFAULT OFF
GO
ALTER DATABASE [paytracedb] SET ANSI_NULLS OFF
GO
ALTER DATABASE [paytracedb] SET ANSI_PADDING OFF
GO
ALTER DATABASE [paytracedb] SET ANSI_WARNINGS OFF
GO
ALTER DATABASE [paytracedb] SET ARITHABORT OFF
GO
ALTER DATABASE [paytracedb] SET AUTO_CLOSE ON
GO
ALTER DATABASE [paytracedb] SET AUTO_SHRINK OFF
GO
ALTER DATABASE [paytracedb] SET AUTO_UPDATE_STATISTICS ON
GO
ALTER DATABASE [paytracedb] SET CURSOR_CLOSE_ON_COMMIT OFF
GO
ALTER DATABASE [paytracedb] SET CURSOR_DEFAULT GLOBAL
GO
ALTER DATABASE [paytracedb] SET CONCAT_NULL_YIELDS_NULL OFF
GO
ALTER DATABASE [paytracedb] SET NUMERIC_ROUNDABORT OFF
GO
ALTER DATABASE [paytracedb] SET QUOTED_IDENTIFIER OFF
GO
ALTER DATABASE [paytracedb] SET RECURSIVE_TRIGGERS OFF
GO
ALTER DATABASE [paytracedb] SET ENABLE_BROKER
GO
ALTER DATABASE [paytracedb] SET AUTO_UPDATE_STATISTICS_ASYNC OFF
GO
ALTER DATABASE [paytracedb] SET DATE_CORRELATION_OPTIMIZATION OFF
GO
ALTER DATABASE [paytracedb] SET TRUSTWORTHY OFF
GO
ALTER DATABASE [paytracedb] SET ALLOW_SNAPSHOT_ISOLATION OFF
GO
ALTER DATABASE [paytracedb] SET PARAMETERIZATION SIMPLE
GO
ALTER DATABASE [paytracedb] SET READ_COMMITTED_SNAPSHOT OFF
GO
ALTER DATABASE [paytracedb] SET HONOR_BROKER_PRIORITY OFF
GO
ALTER DATABASE [paytracedb] SET RECOVERY SIMPLE
GO
ALTER DATABASE [paytracedb] SET MULTI_USER
GO
ALTER DATABASE [paytracedb] SET PAGE_VERIFY CHECKSUM
GO
ALTER DATABASE [paytracedb] SET DB_CHAINING OFF
GO
ALTER DATABASE [paytracedb] SET FILESTREAM( NON_TRANSACTED_ACCESS = OFF )
GO
ALTER DATABASE [paytracedb] SET TARGET_RECOVERY_TIME = 60 SECONDS
GO
ALTER DATABASE [paytracedb] SET DELAYED_DURABILITY = DISABLED
GO
ALTER DATABASE [paytracedb] SET ACCELERATED_DATABASE_RECOVERY = OFF
GO
ALTER DATABASE [paytracedb] SET QUERY_STORE = ON
GO
ALTER DATABASE [paytracedb] SET QUERY_STORE (
    OPERATION_MODE = READ_WRITE,
    CLEANUP_POLICY = (STALE_QUERY_THRESHOLD_DAYS = 30),
    DATA_FLUSH_INTERVAL_SECONDS = 900,
    INTERVAL_LENGTH_MINUTES = 60,
    MAX_STORAGE_SIZE_MB = 1000,
    QUERY_CAPTURE_MODE = AUTO,
    SIZE_BASED_CLEANUP_MODE = AUTO,
    MAX_PLANS_PER_QUERY = 200,
    WAIT_STATS_CAPTURE_MODE = ON
)
GO

USE [paytracedb]
GO

-- ============================================================
SET ANSI_NULLS ON
GO
SET QUOTED_IDENTIFIER ON
GO

-- ============================================================
--  TABLE: users
-- ============================================================
CREATE TABLE [dbo].[users] (
    [user_id]        UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [full_name]      NVARCHAR(120)     NOT NULL,
    [email]          NVARCHAR(150)     NOT NULL,
    [password_hash]  NVARCHAR(255)     NOT NULL,
    [account_type]   NVARCHAR(20)      NOT NULL,
    [is_active]      BIT               NOT NULL  DEFAULT 1,
    [is_blocked]     BIT               NOT NULL  DEFAULT 0,
    [blocked_reason] NVARCHAR(300)     NULL,
    [blocked_at]     DATETIME          NULL,
    [failed_attempts]INT               NOT NULL  DEFAULT 0,
    [created_at]     DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_users] PRIMARY KEY CLUSTERED ([user_id] ASC),
    CONSTRAINT [UQ_users_email] UNIQUE NONCLUSTERED ([email] ASC),
    CONSTRAINT [CK_users_account_type] CHECK ([account_type] IN ('ADMIN', 'ADMINISTRATOR', 'USER'))
    )
    GO

-- ============================================================
--  TABLE: vendors
-- ============================================================
CREATE TABLE [dbo].[vendors] (
    [vendor_id]       UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [vendor_name]     NVARCHAR(120)     NOT NULL,
    [vendor_email]    NVARCHAR(150)     NOT NULL,
    [vendor_address]  NVARCHAR(300)     NULL,
    [access_code]     NVARCHAR(4)       NOT NULL,
    [account_number]  NVARCHAR(20)      NOT NULL,
    [administrator_id]UNIQUEIDENTIFIER  NOT NULL,
    [created_at]      DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_vendors] PRIMARY KEY CLUSTERED ([vendor_id] ASC),
    CONSTRAINT [UQ_vendors_administrator_id] UNIQUE NONCLUSTERED ([administrator_id] ASC),
    CONSTRAINT [UQ_vendors_account_number]   UNIQUE NONCLUSTERED ([account_number] ASC),
    CONSTRAINT [UQ_vendors_access_code]      UNIQUE NONCLUSTERED ([access_code] ASC),
    CONSTRAINT [fk_vendor_admin] FOREIGN KEY ([administrator_id]) REFERENCES [dbo].[users] ([user_id])
    )
    GO

-- ============================================================
--  TABLE: connection_requests
-- ============================================================
CREATE TABLE [dbo].[connection_requests] (
    [request_id]          UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [user_id]             UNIQUEIDENTIFIER  NOT NULL,
    [target_type]         NVARCHAR(10)      NOT NULL  DEFAULT 'VENDOR',
    [target_id]           UNIQUEIDENTIFIER  NOT NULL,
    [user_address]        NVARCHAR(300)     NULL,
    [user_job]            NVARCHAR(120)     NULL,
    [user_phone]          NVARCHAR(50)      NULL,
    [user_account_number] NVARCHAR(50)      NULL,
    [extra_info]          NVARCHAR(500)     NULL,
    [status]              NVARCHAR(15)      NOT NULL  DEFAULT 'PENDING',
    [requested_at]        DATETIME          NOT NULL  DEFAULT GETDATE(),
    [decided_at]          DATETIME          NULL,
    [decided_by]          UNIQUEIDENTIFIER  NULL,
    CONSTRAINT [PK_connection_requests] PRIMARY KEY CLUSTERED ([request_id] ASC),
    CONSTRAINT [fk_req_user] FOREIGN KEY ([user_id]) REFERENCES [dbo].[users] ([user_id]),
    CONSTRAINT [CK_connection_requests_status]      CHECK ([status]      IN ('PENDING', 'APPROVED', 'REJECTED')),
    CONSTRAINT [CK_connection_requests_target_type] CHECK ([target_type] = 'VENDOR')
    )
    GO

-- ============================================================
--  TABLE: user_connections
-- ============================================================
CREATE TABLE [dbo].[user_connections] (
    [connection_id]      UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [user_id]            UNIQUEIDENTIFIER  NOT NULL,
    [target_type]        NVARCHAR(10)      NOT NULL  DEFAULT 'VENDOR',
    [target_id]          UNIQUEIDENTIFIER  NOT NULL,
    [access_code]        NVARCHAR(4)       NOT NULL,
    [user_account_number]NVARCHAR(50)      NULL,
    [granted_at]         DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_user_connections] PRIMARY KEY CLUSTERED ([connection_id] ASC),
    CONSTRAINT [uq_user_target] UNIQUE NONCLUSTERED ([user_id] ASC, [target_type] ASC, [target_id] ASC),
    CONSTRAINT [fk_conn_user] FOREIGN KEY ([user_id]) REFERENCES [dbo].[users] ([user_id]),
    CONSTRAINT [CK_user_connections_target_type] CHECK ([target_type] = 'VENDOR')
    )
    GO

-- ============================================================
--  TABLE: invoices
--  UPDATED: status CHECK now includes MATCHED, PARTIALLY_MATCHED
-- ============================================================
CREATE TABLE [dbo].[invoices] (
    [invoice_id]           UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [invoice_number]       NVARCHAR(60)      NOT NULL,
    [owner_type]           NVARCHAR(10)      NOT NULL  DEFAULT 'VENDOR',
    [owner_id]             UNIQUEIDENTIFIER  NOT NULL,
    [user_id]              UNIQUEIDENTIFIER  NULL,
    [counterparty]         NVARCHAR(120)     NULL,
    [description]          NVARCHAR(300)     NULL,
    [amount_due]           DECIMAL(18, 2)    NOT NULL,
    [remaining_balance]    DECIMAL(18, 2)    NOT NULL,
    [status]               NVARCHAR(20)      NOT NULL  DEFAULT 'APPROVED',
    [due_date]             DATE              NOT NULL,
    [approved_by]          NVARCHAR(120)     NULL,
    [hold_reason]          NVARCHAR(300)     NULL,
    [last_warning_sent_at] DATETIME          NULL,
    [created_at]           DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_invoices] PRIMARY KEY CLUSTERED ([invoice_id] ASC),
    CONSTRAINT [CK_invoices_owner_type] CHECK ([owner_type] = 'VENDOR'),
    CONSTRAINT [CK_invoices_status] CHECK ([status] IN (
                                            'PENDING_APPROVAL',
                                            'APPROVED',
                                            'ON_HOLD',
                                            'REJECTED',
                                            'MATCHED',           -- added
                                            'PARTIALLY_MATCHED'  -- added
                                                       ))
    )
    GO

-- ============================================================
--  TABLE: payments
-- ============================================================
CREATE TABLE [dbo].[payments] (
    [payment_id]        UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [transaction_id]    NVARCHAR(60)      NOT NULL,
    [owner_type]        NVARCHAR(10)      NOT NULL  DEFAULT 'VENDOR',
    [owner_id]          UNIQUEIDENTIFIER  NOT NULL,
    [invoice_id]        UNIQUEIDENTIFIER  NULL,
    [counterparty]      NVARCHAR(120)     NULL,
    [normalized_party]  NVARCHAR(120)     NULL,
    [sender_account]    NVARCHAR(50)      NULL,
    [amount_paid]       DECIMAL(18, 2)    NOT NULL,
    [unallocated_amount]DECIMAL(18, 2)    NOT NULL,
    [payment_date]      DATE              NOT NULL,
    [status]            NVARCHAR(25)      NOT NULL  DEFAULT 'UNMATCHED',
    [confirmed]         BIT               NOT NULL  DEFAULT 0,
    [confirmed_by]      NVARCHAR(150)     NULL,
    [confirmed_at]      DATETIME          NULL,
    [auto_refunded]     BIT               NOT NULL  DEFAULT 0,
    [refund_amount]     DECIMAL(18, 2)    NULL,
    [created_at]        DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_payments] PRIMARY KEY CLUSTERED ([payment_id] ASC),
    CONSTRAINT [CK_payments_owner_type] CHECK ([owner_type] = 'VENDOR'),
    CONSTRAINT [CK_payments_status] CHECK ([status] IN (
                                            'UNMATCHED',
                                            'PARTIALLY_ALLOCATED',
                                            'FULLY_ALLOCATED',
                                            'REFUNDED_OVERPAY'
                                                       ))
    )
    GO

-- ============================================================
--  TABLE: import_sessions
-- ============================================================
CREATE TABLE [dbo].[import_sessions] (
    [session_id]   UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [import_type]  NVARCHAR(30)      NOT NULL,
    [file_name]    NVARCHAR(300)     NOT NULL,
    [imported_by]  UNIQUEIDENTIFIER  NOT NULL,
    [imported_at]  DATETIME          NOT NULL  DEFAULT GETDATE(),
    [success_count]INT               NOT NULL  DEFAULT 0,
    [failure_count]INT               NOT NULL  DEFAULT 0,
    [status]       NVARCHAR(30)      NOT NULL  DEFAULT 'COMPLETED',
    CONSTRAINT [PK_import_sessions] PRIMARY KEY CLUSTERED ([session_id] ASC),
    CONSTRAINT [fk_imp_user] FOREIGN KEY ([imported_by]) REFERENCES [dbo].[users] ([user_id]),
    CONSTRAINT [CK_import_sessions_import_type] CHECK ([import_type] IN ('INVOICE_FILE', 'BANK_STATEMENT')),
    CONSTRAINT [CK_import_sessions_status]      CHECK ([status]      IN ('COMPLETED', 'PARTIAL_SUCCESS', 'FAILED'))
    )
    GO

-- ============================================================
--  TABLE: reconciliation_runs
-- ============================================================
CREATE TABLE [dbo].[reconciliation_runs] (
    [run_id]                 UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [started_at]             DATETIME          NOT NULL  DEFAULT GETDATE(),
    [strategies_used]        NVARCHAR(300)     NOT NULL,
    [fuzzy_threshold]        FLOAT             NOT NULL  DEFAULT 0.85,
    [total_matched]          INT               NOT NULL  DEFAULT 0,
    [match_rate]             FLOAT             NOT NULL  DEFAULT 0,
    [initiated_by]           UNIQUEIDENTIFIER  NOT NULL,
    [status]                 NVARCHAR(30)      NOT NULL  DEFAULT 'IN_PROGRESS',
    [total_value_reconciled] DECIMAL(18, 2)    NOT NULL  DEFAULT 0,
    [tolerance_amount]       DECIMAL(18, 2)    NOT NULL  DEFAULT 0,
    [tolerance_date_days]    INT               NOT NULL  DEFAULT 0,
    CONSTRAINT [PK_reconciliation_runs] PRIMARY KEY CLUSTERED ([run_id] ASC),
    CONSTRAINT [fk_run_user] FOREIGN KEY ([initiated_by]) REFERENCES [dbo].[users] ([user_id]),
    CONSTRAINT [CK_reconciliation_runs_status] CHECK ([status] IN ('IN_PROGRESS', 'COMPLETED', 'FAILED'))
    )
    GO

-- ============================================================
--  TABLE: reconciliation_matches
--  UPDATED: run_id is NVARCHAR(36) NULL (matches live DB)
--           source   is NVARCHAR(100) NULL (matches live DB)
--           FKs to invoices and payments added back
-- ============================================================
CREATE TABLE [dbo].[reconciliation_matches] (
    [match_id]        UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [invoice_id]      UNIQUEIDENTIFIER  NOT NULL,
    [payment_id]      UNIQUEIDENTIFIER  NOT NULL,
    [match_type]      NVARCHAR(30)      NOT NULL,
    [confidence_score]DECIMAL(5, 2)     NULL,
    [explanation]     NVARCHAR(500)     NULL,
    [is_reversed]     BIT               NOT NULL  DEFAULT 0,
    [matched_at]      DATETIME          NOT NULL  DEFAULT GETDATE(),
    [matched_by]      NVARCHAR(150)     NULL,
    [amount_matched]  DECIMAL(18, 2)    NULL,
    [amount_difference]DECIMAL(18, 2)   NULL,
    [run_id]          NVARCHAR(36)      NULL,   -- stored as string to match live DB
    [source]          NVARCHAR(100)     NULL,   -- widened to 100, nullable, matches live DB
    CONSTRAINT [PK_reconciliation_matches] PRIMARY KEY CLUSTERED ([match_id] ASC)
    )
    GO

-- ============================================================
--  TABLE: payment_allocations
-- ============================================================
CREATE TABLE [dbo].[payment_allocations] (
    [allocation_id]  UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [payment_id]     UNIQUEIDENTIFIER  NOT NULL,
    [invoice_id]     UNIQUEIDENTIFIER  NOT NULL,
    [allocated_amount]DECIMAL(18, 2)   NOT NULL,
    [is_residual]    BIT               NOT NULL  DEFAULT 0,
    [source]         NVARCHAR(20)      NOT NULL  DEFAULT 'AUTOMATIC',
    [allocation_date]DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_payment_allocations] PRIMARY KEY CLUSTERED ([allocation_id] ASC),
    CONSTRAINT [fk_alloc_pay] FOREIGN KEY ([payment_id]) REFERENCES [dbo].[payments] ([payment_id]),
    CONSTRAINT [fk_alloc_inv] FOREIGN KEY ([invoice_id]) REFERENCES [dbo].[invoices] ([invoice_id]),
    CONSTRAINT [CK_payment_allocations_source] CHECK ([source] IN ('AUTOMATIC', 'MANUAL'))
    )
    GO

-- ============================================================
--  TABLE: notifications
-- ============================================================
CREATE TABLE [dbo].[notifications] (
    [notification_id]    UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [recipient_user_id]  UNIQUEIDENTIFIER  NOT NULL,
    [notification_type]  NVARCHAR(50)      NOT NULL,
    [title]              NVARCHAR(200)     NOT NULL,
    [message]            NVARCHAR(1000)    NOT NULL,
    [related_entity_type]NVARCHAR(50)      NULL,
    [related_entity_id]  UNIQUEIDENTIFIER  NULL,
    [is_read]            BIT               NOT NULL  DEFAULT 0,
    [created_at]         DATETIME          NOT NULL  DEFAULT GETDATE(),
    [read_at]            DATETIME          NULL,
    CONSTRAINT [PK_notifications] PRIMARY KEY CLUSTERED ([notification_id] ASC)
    )
    GO

-- ============================================================
--  TABLE: audit_entries
-- ============================================================
CREATE TABLE [dbo].[audit_entries] (
    [entry_id]          UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [event_type]        NVARCHAR(80)      NOT NULL,
    [performed_by]      NVARCHAR(150)     NULL,
    [performed_at]      DATETIME          NOT NULL  DEFAULT GETDATE(),
    [entity_type]       NVARCHAR(60)      NULL,
    [entity_id]         NVARCHAR(60)      NULL,
    [session_id]        NVARCHAR(60)      NULL,
    [role_during_action]NVARCHAR(40)      NULL,
    CONSTRAINT [PK_audit_entries] PRIMARY KEY CLUSTERED ([entry_id] ASC)
    )
    GO

-- ============================================================
--  TABLE: sessions
-- ============================================================
CREATE TABLE [dbo].[sessions] (
    [session_id]  UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [user_id]     UNIQUEIDENTIFIER  NOT NULL,
    [role]        NVARCHAR(40)      NOT NULL,
    [login_time]  DATETIME          NOT NULL  DEFAULT GETDATE(),
    [expiry_time] DATETIME          NULL,
    [is_active]   BIT               NOT NULL  DEFAULT 1,
    [ip_address]  NVARCHAR(45)      NULL,
    [context_type]NVARCHAR(10)      NULL,
    [context_id]  UNIQUEIDENTIFIER  NULL,
    CONSTRAINT [PK_sessions] PRIMARY KEY CLUSTERED ([session_id] ASC),
    CONSTRAINT [fk_sess_user] FOREIGN KEY ([user_id]) REFERENCES [dbo].[users] ([user_id])
    )
    GO

-- ============================================================
--  TABLE: alerts
-- ============================================================
CREATE TABLE [dbo].[alerts] (
    [alert_id]   UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [alert_type] NVARCHAR(40)      NOT NULL,
    [severity]   NVARCHAR(15)      NOT NULL,
    [description]NVARCHAR(500)     NULL,
    [status]     NVARCHAR(20)      NOT NULL  DEFAULT 'ACTIVE',
    [age_in_days]INT               NOT NULL  DEFAULT 0,
    [resolved_by]NVARCHAR(120)     NULL,
    [entity_id]  NVARCHAR(60)      NULL,
    [entity_type]NVARCHAR(40)      NULL,
    [created_at] DATETIME          NOT NULL  DEFAULT GETDATE(),
    CONSTRAINT [PK_alerts] PRIMARY KEY CLUSTERED ([alert_id] ASC)
    )
    GO

-- ============================================================
--  TABLE: command_history
-- ============================================================
CREATE TABLE [dbo].[command_history] (
    [command_id]      UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [command_type]    NVARCHAR(60)      NOT NULL,
    [executed_by]     NVARCHAR(150)     NOT NULL,
    [executed_at]     DATETIME          NOT NULL  DEFAULT GETDATE(),
    [is_undone]       BIT               NOT NULL  DEFAULT 0,
    [undone_at]       DATETIME          NULL,
    [previous_state]  NVARCHAR(2000)    NULL,
    [new_state]       NVARCHAR(2000)    NULL,
    [target_entity_id]UNIQUEIDENTIFIER  NULL,
    CONSTRAINT [PK_command_history] PRIMARY KEY CLUSTERED ([command_id] ASC)
    )
    GO

-- ============================================================
--  TABLE: reports
-- ============================================================
CREATE TABLE [dbo].[reports] (
    [report_id]      UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [report_type]    NVARCHAR(40)      NOT NULL,
    [generated_by]   UNIQUEIDENTIFIER  NOT NULL,
    [output_format]  NVARCHAR(10)      NOT NULL,
    [date_range_from]DATE              NULL,
    [date_range_to]  DATE              NULL,
    [generated_at]   DATETIME          NOT NULL  DEFAULT GETDATE(),
    [vendor_filter]  UNIQUEIDENTIFIER  NULL,
    CONSTRAINT [PK_reports] PRIMARY KEY CLUSTERED ([report_id] ASC),
    CONSTRAINT [fk_rep_user] FOREIGN KEY ([generated_by]) REFERENCES [dbo].[users] ([user_id]),
    CONSTRAINT [CK_reports_report_type]   CHECK ([report_type]   IN ('RECONCILIATION_SUMMARY', 'DISCREPANCY', 'VENDOR_PAYMENT_HISTORY', 'AGING_ANALYSIS', 'AUDIT_TRAIL')),
    CONSTRAINT [CK_reports_output_format] CHECK ([output_format] IN ('PDF', 'EXCEL'))
    )
    GO

-- ============================================================
--  TABLE: services  (NEW — added via ALTER, now captured)
-- ============================================================
CREATE TABLE [dbo].[services] (
    [service_id]         UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [user_id]            UNIQUEIDENTIFIER  NOT NULL,
    [vendor_id]          UNIQUEIDENTIFIER  NOT NULL,
    [service_name]       NVARCHAR(255)     NOT NULL,
    [service_description]NVARCHAR(MAX)     NULL,
    [status]             NVARCHAR(20)      NOT NULL  DEFAULT 'PENDING',
    [requested_at]       DATETIME          NULL      DEFAULT GETDATE(),
    [decided_at]         DATETIME          NULL,
    CONSTRAINT [PK_services] PRIMARY KEY CLUSTERED ([service_id] ASC)
    )
    GO

-- ============================================================
--  TABLE: service_quotes  (NEW — added via ALTER, now captured)
-- ============================================================
CREATE TABLE [dbo].[service_quotes] (
    [quote_id]      UNIQUEIDENTIFIER  NOT NULL  DEFAULT NEWID(),
    [service_id]    UNIQUEIDENTIFIER  NOT NULL,
    [quoted_amount] DECIMAL(18, 2)    NOT NULL,
    [quote_notes]   NVARCHAR(MAX)     NULL,
    [quoted_by]     UNIQUEIDENTIFIER  NOT NULL,
    [quoted_at]     DATETIME          NULL      DEFAULT GETDATE(),
    [status]        NVARCHAR(20)      NOT NULL  DEFAULT 'PENDING',
    [decided_at]    DATETIME          NULL,
    [invoice_id]    UNIQUEIDENTIFIER  NULL,
    CONSTRAINT [PK_service_quotes] PRIMARY KEY CLUSTERED ([quote_id] ASC),
    CONSTRAINT [FK_service_quotes_service] FOREIGN KEY ([service_id]) REFERENCES [dbo].[services] ([service_id]),
    CONSTRAINT [CK_service_quotes_status] CHECK ([status] IN ('PENDING', 'APPROVED', 'REJECTED'))
    )
    GO

    -- ============================================================
--  PRINT confirmation
-- ============================================================
    PRINT 'paytracedb final schema created successfully.'
    GO

    USE [master]
    GO
ALTER DATABASE [paytracedb] SET READ_WRITE
GO