# Wallet service

A Spring Boot API for moving whole paise between accounts.

## Run locally

With JDK 17+ and Maven 3.6.3+ installed, run `mvn spring-boot:run` from the repository root. The API listens at `http://127.0.0.1:8080`.

Run `mvn test` to check that a transfer can spend the full available balance and that a refused transfer leaves both balances intact. Both tests exercise account creation, deposit, transfer and balance reads through Spring MVC.

## API

Send JSON with `Content-Type: application/json` for deposits and transfers. Amounts must be positive JSON integers within the signed 64-bit range. Account IDs are UUIDs returned by the service.

| Method and path | Request body | Success |
| --- | --- | --- |
| `POST /accounts` | None | `201 Created` with a `Location` header and an account balance of zero |
| `GET /accounts/{id}` | None | `200 OK` with the account balance |
| `POST /accounts/{id}/deposits` | `{"amountPaise":500}` | `200 OK` with the updated account balance |
| `POST /transfers` | `{"fromAccountId":"<source UUID>","toAccountId":"<destination UUID>","amountPaise":250}` | `204 No Content` |

An account balance response contains `accountId` and `balancePaise`. Invalid input or a transfer to the same account returns `400`. An unknown account returns `404`. A transfer with insufficient funds or an operation that would overflow a balance returns `409`, with a machine-readable `code` in the problem response.

## How balances stay consistent

A single in-memory service lock covers balance reads, deposits and transfers. A transfer checks both accounts, available funds and destination capacity before writing either balance. Restarting the app clears balances. Repeating a successful deposit or transfer applies it again.

## One thing I'd change

I’d persist balances in a database and put both transfer updates in one transaction so balances survive a restart.
