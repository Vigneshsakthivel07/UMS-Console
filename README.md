# University Management System

## Requirements

- Java 25
- Maven 3.9+
- MySQL 8+

## Database setup

Run `src/main/resources/schema.sql` in MySQL to create the schema. Configure the
connection with `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and optionally
`DB_DRIVER`. Environment variables take precedence over `db.properties`.
Avoid committing credentials; the bundled properties are only local defaults.

On first application launch, create the initial administrator account when
prompted. Administrators can add additional admin and accountant accounts.
Passwords are stored as BCrypt hashes. On startup, legacy unhashed passwords
are migrated automatically; placeholder accounts are disabled and require
recreation/reset. Back up the database before upgrading.
Every role can change its password from its dashboard after confirming the
current password.

## Build and run

```shell
mvn package
mvn exec:java -Dexec.mainClass=UniversityApplication
```

For PowerShell, quote Maven system properties if the shell interprets `=`.

The database integration suites are opt-in:

```shell
mvn -Dacademic.integration=true -Daccounting.integration=true -Duser.integration=true test
```

Payments are recorded by staff; no payment-provider integration or partial
refund gateway is configured. Partial staff-recorded refunds use the refund
ledger; run `src/main/resources/migrations/V2__payment_refunds.sql` on existing
databases. Exam grades can be entered explicitly or calculated using
`UMS_GRADE_BANDS` (for example `90:A,80:B,70:C,60:D,0:F`); set the cutoffs to
the institution's approved scale before enabling automatic grades.
