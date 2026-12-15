# Payment recovery API

This Spring Boot API simulates payment outcomes, retries eligible payments, and records every attempt. Operators can optionally request an AI explanation of a payment's current recovery status.

## Run locally

Use Java 21 and create a MySQL database named `payment_recovery`. Set `SPRING_DATASOURCE_USERNAME` and `SPRING_DATASOURCE_PASSWORD` in your run environment. Override `SPRING_DATASOURCE_URL` if MySQL runs somewhere other than `localhost:3306`.

Set `PAYMENT_OPERATOR_PASSWORD` for the `operator` account and `PAYMENT_VIEWER_PASSWORD` for the `viewer` account. Use distinct passwords. An account is available only when its password is configured. The application keeps these two role-based accounts in memory.

```powershell
.\mvnw.cmd spring-boot:run
```

## API access

Use HTTP Basic credentials to authenticate and HTTPS when accessing the app over a network. Before a `POST` or `PATCH`, send `GET /api/csrf` with your credentials. Keep the returned session cookie for subsequent requests and send the returned `token` using the header named in `headerName`.

| Method and route | Access | Request body |
| --- | --- | --- |
| `GET /api/payments` | Viewer or operator | |
| `GET /api/payments/{id}` | Viewer or operator | |
| `GET /api/payments/status/{status}` | Viewer or operator | |
| `GET /api/payments/{id}/attempts` | Viewer or operator | |
| `POST /api/payments` | Operator | `{"amount": 10.00}` |
| `PATCH /api/payments/{id}/process` | Operator | `{"outcome":"BANK_SERVER_DOWN"}` |
| `PATCH /api/payments/{id}/retry` | Operator | `{"outcome":"SUCCESS"}` |
| `POST /api/payments/{id}/recovery-explanation` | Operator | |

## Enable AI explanations

Set `SPRING_AI_MODEL_CHAT=openai` and `OPENAI_API_KEY` in the run environment before starting the app. Use `SPRING_AI_OPENAI_CHAT_MODEL` to select a different chat model. The explanation endpoint sends the status, recognized failure reason, and retry count to the provider. It returns an `explanation` field and leaves the payment state untouched. With chat disabled, the endpoint returns HTTP 503 for an existing payment.

## Test

```powershell
.\mvnw.cmd clean test
```

The tests use an in-memory H2 database and a fake chat model, with no MySQL credentials or API key required.
