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
refund ledger is configured. Exam grades are entered explicitly because no
institutional grade bands are defined.
