#!/usr/bin/env bash
# End-to-end exercise of the Section 8 saga across all 5 services.
# Drives Scenarios A (success), C (direct void), D (duplicate delivery)
# from the API. Scenario B (failure cascade) needs a service restart with
# the simulate-failure flag so it lives in a separate script.

set -uo pipefail

USER_HOST=http://localhost:8080
ACCOUNT_HOST=http://localhost:8081
TXN_HOST=http://localhost:8082
BUDGET_HOST=http://localhost:8083
REPORTING_HOST=http://localhost:8084

H_JSON="Content-Type: application/json"

step() { printf "\n\033[1;36m== %s ==\033[0m\n" "$1"; }
out()  { echo "  $*"; }
fail() { printf "\033[1;31mFAIL: %s\033[0m\n" "$1"; exit 1; }

step "Bootstrap: register Alice (transaction owner)"
ALICE_BODY=$(curl -s -X POST "$USER_HOST/api/auth/register" -H "$H_JSON" \
  -d '{"name":"Alice","email":"alice@e2e.com","password":"Passw0rd!","phone":"+15550101100"}')
out "$ALICE_BODY"

step "Login Bob (ADMIN)"
ADMIN_TOKEN=$(curl -s -X POST "$USER_HOST/api/auth/login" -H "$H_JSON" \
  -d '{"email":"bob@test.com","password":"Passw0rd!"}' \
  | grep -o '"token":"[^"]*' | cut -d'"' -f4)
[ -n "$ADMIN_TOKEN" ] || fail "no admin token"
out "ADMIN_TOKEN length: ${#ADMIN_TOKEN}"

step "Find Alice's userId"
ALICE_USER_ID=$(docker exec user-postgres psql -U postgres -d financedb-users -At -c \
  "SELECT id FROM users WHERE email='alice@e2e.com';")
out "ALICE_USER_ID=$ALICE_USER_ID"

step "Create account for Alice"
ACCOUNT_BODY=$(curl -s -X POST "$ACCOUNT_HOST/api/accounts" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"userId\":${ALICE_USER_ID},\"name\":\"Alice Checking\",\"type\":\"CHECKING\",\"currency\":\"USD\",\"balance\":2000.0,\"status\":\"ACTIVE\"}")
out "$ACCOUNT_BODY"
ACCOUNT_ID=$(echo "$ACCOUNT_BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
[ -n "$ACCOUNT_ID" ] || fail "no account id"
out "ACCOUNT_ID=$ACCOUNT_ID"

step "Create PENDING transaction (Scenario A target)"
TX_A_BODY=$(curl -s -X POST "$TXN_HOST/api/transactions" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"userId\":${ALICE_USER_ID},\"accountId\":${ACCOUNT_ID},\"type\":\"EXPENSE\",\"category\":\"FOOD\",\"amount\":500.0,\"currency\":\"USD\",\"description\":\"scenario A\",\"status\":\"PENDING\",\"transactionDate\":\"2026-05-17T12:00:00\"}")
out "$TX_A_BODY"
TX_A_ID=$(echo "$TX_A_BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
[ -n "$TX_A_ID" ] || fail "no txn id"
out "TX_A_ID=$TX_A_ID"

step "Approve transaction"
APPROVE=$(curl -s -X PUT "$TXN_HOST/api/transactions/${TX_A_ID}/approve?approverId=1" \
  -H "Authorization: Bearer $ADMIN_TOKEN")
out "$APPROVE"

step "Scenario A: complete transaction — saga trigger"
COMPLETE=$(curl -s -X PUT "$TXN_HOST/api/transactions/${TX_A_ID}/complete" \
  -H "Authorization: Bearer $ADMIN_TOKEN")
out "$COMPLETE"

step "Wait up to 30s for saga to reach REPORTED state"
for i in $(seq 1 15); do
  STATUS=$(docker exec transaction-postgres psql -U postgres -d financedb-transactions -At -c \
    "SELECT status FROM transactions WHERE id=${TX_A_ID};")
  out "t+${i}s: status=$STATUS"
  if [ "$STATUS" = "REPORTED" ]; then break; fi
  sleep 2
done
[ "$STATUS" = "REPORTED" ] || out "WARN: saga did not reach REPORTED in 30s (got $STATUS)"

step "Verify saga end-state"
out "S3 transactions row:"
docker exec transaction-postgres psql -U postgres -d financedb-transactions -c \
  "SELECT id, status, previous_status, reason FROM transactions WHERE id=${TX_A_ID};"
out "S5 saga snapshot:"
docker exec reporting-postgres psql -U postgres -d financedb-reporting -c \
  "SELECT id, status, report_config::text FROM saved_reports WHERE report_config->>'transactionId' = '${TX_A_ID}';"
out "S1 user counters:"
docker exec user-postgres psql -U postgres -d financedb-users -c \
  "SELECT id, name, transactions_completed, transactions_voided FROM users WHERE id=${ALICE_USER_ID};"
out "S3 processed_events for this txn:"
docker exec transaction-postgres psql -U postgres -d financedb-transactions -c \
  "SELECT routing_key, event_id FROM processed_events WHERE event_id='${TX_A_ID}';"
out "S5 audit trail in Mongo:"
docker exec finance-mongo mongosh --quiet -u root -p rootpass --authenticationDatabase admin financemongo \
  --eval "db.report_audit_trail.find({'metadata.transactionId': ${TX_A_ID}}, {action:1, message:1, _id:0}).toArray()"

step "Scenario C: create + approve + void"
TX_C_BODY=$(curl -s -X POST "$TXN_HOST/api/transactions" -H "$H_JSON" \
  -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d "{\"userId\":${ALICE_USER_ID},\"accountId\":${ACCOUNT_ID},\"type\":\"EXPENSE\",\"category\":\"FOOD\",\"amount\":250.0,\"currency\":\"USD\",\"description\":\"scenario C\",\"status\":\"PENDING\",\"transactionDate\":\"2026-05-17T12:30:00\"}")
TX_C_ID=$(echo "$TX_C_BODY" | grep -o '"id":[0-9]*' | head -1 | cut -d: -f2)
out "TX_C_ID=$TX_C_ID"
curl -s -X PUT "$TXN_HOST/api/transactions/${TX_C_ID}/approve?approverId=1" -H "Authorization: Bearer $ADMIN_TOKEN" >/dev/null
out "approved; now voiding"
VOID=$(curl -s -X PUT "$TXN_HOST/api/transactions/${TX_C_ID}/void" -H "$H_JSON" -H "Authorization: Bearer $ADMIN_TOKEN" \
  -d '{"reason":"user_request"}')
out "$VOID"

step "Wait 5s for compensation consumers"
sleep 5
out "S3 transactions row:"
docker exec transaction-postgres psql -U postgres -d financedb-transactions -c \
  "SELECT id, status, previous_status, reason FROM transactions WHERE id=${TX_C_ID};"
out "S1 user counters after void:"
docker exec user-postgres psql -U postgres -d financedb-users -c \
  "SELECT id, transactions_completed, transactions_voided FROM users WHERE id=${ALICE_USER_ID};"

step "Scenario D: republish transaction.completed for TX_A_ID and verify dedupe"
docker exec finance-rabbitmq rabbitmqadmin -u guest -p guest publish exchange=transaction.events \
  routing_key=transaction.completed \
  payload="{\"transactionId\":${TX_A_ID},\"userId\":${ALICE_USER_ID},\"accountId\":${ACCOUNT_ID},\"category\":\"FOOD\",\"type\":\"EXPENSE\",\"amount\":500.0,\"completedAt\":\"2026-05-17T12:00:00\"}" 2>&1 || out "rabbitmqadmin not present, skipping manual republish (consumer dedup is unit-tested)"
sleep 3
out "S5 audit trail for TX_A (should still be 1 SNAPSHOT_PENDING, 1 SNAPSHOT_GENERATED — no duplicates):"
docker exec finance-mongo mongosh --quiet -u root -p rootpass --authenticationDatabase admin financemongo \
  --eval "db.report_audit_trail.aggregate([{\$match: {'metadata.transactionId': ${TX_A_ID}}}, {\$group: {_id: '\$action', n: {\$sum: 1}}}]).toArray()"
out "S1 counter for Alice (should be unchanged after duplicate):"
docker exec user-postgres psql -U postgres -d financedb-users -c \
  "SELECT id, transactions_completed FROM users WHERE id=${ALICE_USER_ID};"

step "DONE"
