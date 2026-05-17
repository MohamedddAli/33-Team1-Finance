# M3 Reporting Endpoints Documentation

This document outlines the API endpoints for the Finance Tracker Reporting Service, focusing on Analytics, Audit, and Messaging Health endpoints.

---

## 1. Get Financial Health Score

Calculates the financial health score for a given user within a date range.

- **Endpoint**: `GET /api/reports/analytics/health`
- **Method**: `GET`
- **Authentication**: Required (`Bearer Token`)

### Request Parameters
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `userId` | `Long` | Yes | ID of the user. |
| `startDate` | `LocalDate` | Yes | Start date in `YYYY-MM-DD` format. |
| `endDate` | `LocalDate` | Yes | End date in `YYYY-MM-DD` format. |

### Validation Rules
- `startDate` cannot be after `endDate`.
- User ID must exist.
- User must be the owner of the data or an `ADMIN`.

### Responses

**200 OK**
```json
{
  "savingsRate": 66.7,
  "budgetAdherenceRate": 50.0,
  "goalProgressRate": 50.0,
  "accountLiquidityRate": 86.1,
  "compositeScore": 61.3,
  "recommendations": ["Great job on your savings!"]
}
```

**400 Bad Request**
```json
{
  "message": "Start date cannot be after end date"
}
```

**401 Unauthorized** (Missing or invalid token)
**403 Forbidden** (User trying to access another user's data)
**404 Not Found** (User ID does not exist)

### cURL Example
```bash
curl -X GET "http://localhost:8080/api/reports/analytics/health?userId=1&startDate=2026-03-01&endDate=2026-03-31" \
     -H "Authorization: Bearer <TOKEN>"
```

### Postman Verification
- Set Method to `GET`.
- Enter URL with query parameters.
- Go to **Authorization** tab, select **Bearer Token** and paste your token.
- Send request and verify 200 OK.

---

## 2. Get Report Generation Audit Summary

Retrieves an aggregated summary of report generation metrics.

- **Endpoint**: `GET /api/reports/analytics/audit`
- **Method**: `GET`
- **Authentication**: Required (`ADMIN` only)

### Request Parameters
| Parameter | Type | Required | Description |
|-----------|------|----------|-------------|
| `startDate` | `LocalDate` | Yes | Start date in `YYYY-MM-DD` format. |
| `endDate` | `LocalDate` | Yes | End date in `YYYY-MM-DD` format. |

### Validation Rules
- `startDate` cannot be after `endDate`.
- Token role must be `ADMIN`.

### Responses

**200 OK**
```json
[
  {
    "reportType": "MONTHLY_SUMMARY",
    "successCount": 6,
    "failureCount": 2,
    "successRate": 0.75,
    "totalPagesProduced": 25.2,
    "regenerationCount": 1
  }
]
```

**403 Forbidden** (If user is not an `ADMIN`)

### cURL Example
```bash
curl -X GET "http://localhost:8080/api/reports/analytics/audit?startDate=2026-03-01&endDate=2026-03-31" \
     -H "Authorization: Bearer <ADMIN_TOKEN>"
```

### Postman Verification
- Ensure the token belongs to an ADMIN.
- Verify that aggregated metrics correctly sum up events logged in MongoDB.

---

## 3. Messaging Health Check

Verifies the health of the messaging broker (RabbitMQ) integration for the reporting service.

- **Endpoint**: `GET /api/reports/messaging/health`
- **Method**: `GET`
- **Authentication**: None required

### Responses

**200 OK**
```json
{
  "status": "UP",
  "broker": "RabbitMQ"
}
```

### cURL Example
```bash
curl -X GET "http://localhost:8080/api/reports/messaging/health"
```

### Postman Verification
- Direct `GET` request without authorization should return `200 OK` and `"status": "UP"`.

---

## Common Errors
- `400 Bad Request`: Generally occurs when query parameters are missing or invalid, or if `startDate > endDate`.
- `401 Unauthorized`: Occurs when the `Authorization` header is missing or the token has expired.
- `403 Forbidden`: Role mismatch (e.g. USER trying to access ADMIN audit endpoint) or accessing another user's data.
- `404 Not Found`: Trying to fetch data for a non-existent entity.
- `500 Internal Server Error`: Unexpected backend exceptions, database connection issues, or unhandled null pointers.
