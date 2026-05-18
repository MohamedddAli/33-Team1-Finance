#!/usr/bin/env bash
# Demo flow for presentation: shows the Transaction Completion Saga (forward
# ripple to budget + reporting) and the void compensation cascade on a single
# transaction. Mirrors the demo brief: PUT /complete then PUT /void.

set -uo pipefail

USER_HOST=http://localhost:8080
ACCOUNT_HOST=http://localhost:8081
TXN_HOST=http://localhost:8082
BUDGET_HOST=http://localhost:8083

H_JSON="Content-Type: application/json"

step() { printf "\n\033[1;36m== %s ==\033[0m\n" "$1"; }
out()  { echo "  $*"; }

step "Login Bob (ADMIN)"
ADMIN_TOKEN=$(curl -s -X POST "$USER_HOST/api/auth/login" -H "$H_JSON" \
  -d '{"email":"bob@test.com","password":"Passw0rd!"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)
out "ADMIN_TOKEN length: ${#ADMIN_TOKEN}"

step "Resolve Alice's userId"
ALICE_USER_ID=$(docker exec user-postgres psql -U postgres -d financedb-users -At -c \
  "SELECT id FROM users WHERE email='alice@e2e.com';")
out "ALICE_USER_ID=$ALICE_USER_ID"

step "Create Alice account"
ACCOUNT_BODY=$(curl -s -X POST "$ACCOUNT_HOST/api/accounts" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"userId\":${ALICE_USER_ID},\"name\":\"Alice Checking\",\"type\":\"CHECKING\",\"currency\":\"USD\",\"balance\":2000.0,\"status\":\"ACTIVE\"}")
ACCOUNT_ID=$(echo "$ACCOUNT_BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
out "ACCOUNT_ID=$ACCOUNT_ID"

step "Create FOOD budget for Alice (so spent counter has a target)"
BUDGET_BODY=$(curl -s -X POST "$BUDGET_HOST/api/budgets" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"userId\":${ALICE_USER_ID},\"category\":\"FOOD\",\"budgetAmount\":1000.0,\"spentAmount\":0.0,\"period\":\"MONTHLY\",\"startDate\":\"2026-05-01\",\"endDate\":\"2026-05-31\",\"status\":\"ACTIVE\"}")
out "$BUDGET_BODY"

step "Create PENDING transaction (\$500 FOOD)"
TX_BODY=$(curl -s -X POST "$TXN_HOST/api/transactions" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"userId\":${ALICE_USER_ID},\"accountId\":${ACCOUNT_ID},\"type\":\"EXPENSE\",\"category\":\"FOOD\",\"amount\":500.0,\"currency\":\"USD\",\"description\":\"demo dinner\",\"status\":\"PENDING\",\"transactionDate\":\"2026-05-18T12:00:00\"}")
TX_ID=$(echo "$TX_BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
out "TX_ID=$TX_ID"

step "Approve transaction"
curl -s -X PUT "$TXN_HOST/api/transactions/${TX_ID}/approve?approverId=1" \
  -H "Authorization: Bearer $ADMIN_TOKEN" > /dev/null
out "approved"

step "==== FORWARD PATH: PUT /api/transactions/${TX_ID}/complete ===="
curl -s -X PUT "$TXN_HOST/api/transactions/${TX_ID}/complete" \
  -H "Authorization: Bearer $ADMIN_TOKEN" > /dev/null

step "Wait for saga to reach REPORTED"
for i in $(seq 1 15); do
  STATUS=$(docker exec transaction-postgres psql -U postgres -d financedb-transactions -At -c \
    "SELECT status FROM transactions WHERE id=${TX_ID};")
  out "t+${i}s: txn ${TX_ID} status=$STATUS"
  if [ "$STATUS" = "REPORTED" ]; then break; fi
  sleep 2
done

step "Forward-path observed state"
out "S3 transaction:"
docker exec transaction-postgres psql -U postgres -d financedb-transactions -c \
  "SELECT id, status FROM transactions WHERE id=${TX_ID};"
out "S4 budget (spent_amount should be \$500):"
docker exec budget-postgres psql -U postgres -d financedb-budgets -c \
  "SELECT id, user_id, category::text, spent_amount, status::text FROM budgets WHERE user_id=${ALICE_USER_ID};"
out "S5 saga snapshot (status should be GENERATED):"
docker exec reporting-postgres psql -U postgres -d financedb-reporting -c \
  "SELECT id, status, report_config->>'amount' as amt FROM saved_reports WHERE report_config->>'transactionId' = '${TX_ID}';"
out "S5 audit trail (Mongo):"
docker exec finance-mongo mongosh --quiet -u root -p rootpass --authenticationDatabase admin financemongo \
  --eval "db.report_audit_trail.find({'metadata.transactionId': ${TX_ID}}, {action:1, _id:0}).toArray()"

step "==== COMPENSATION: PUT /api/transactions/${TX_ID}/void ===="
VOID=$(curl -s -X PUT "$TXN_HOST/api/transactions/${TX_ID}/void" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d '{"reason":"customer chargeback"}')
out "$VOID"

step "Wait 8s for compensation consumers"
sleep 8

step "Compensation-cascade observed state"
out "S3 transaction (status=VOIDED, previousStatus=REPORTED):"
docker exec transaction-postgres psql -U postgres -d financedb-transactions -c \
  "SELECT id, status, previous_status, reason FROM transactions WHERE id=${TX_ID};"
out "S4 budget (spent_amount should now be \$0 — rolled back):"
docker exec budget-postgres psql -U postgres -d financedb-budgets -c \
  "SELECT id, user_id, category::text, spent_amount, status::text FROM budgets WHERE user_id=${ALICE_USER_ID};"
out "S5 saga snapshot (status should be ARCHIVED):"
docker exec reporting-postgres psql -U postgres -d financedb-reporting -c \
  "SELECT id, status, report_config->>'amount' as amt FROM saved_reports WHERE report_config->>'transactionId' = '${TX_ID}';"
out "S5 audit trail (Mongo, should include SNAPSHOT_ARCHIVED):"
docker exec finance-mongo mongosh --quiet -u root -p rootpass --authenticationDatabase admin financemongo \
  --eval "db.report_audit_trail.find({'metadata.transactionId': ${TX_ID}}, {action:1, _id:0}).toArray()"
out "S1 user counters (transactions_completed should decrement, transactions_voided increment):"
docker exec user-postgres psql -U postgres -d financedb-users -c \
  "SELECT id, transactions_completed, transactions_voided FROM users WHERE id=${ALICE_USER_ID};"

step "DONE"
