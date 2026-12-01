#!/usr/bin/env sh
set -eu

BASE_URL="${SMOKE_BASE_URL:-http://localhost:8080/postgraduate}"

health_response="$(curl --fail --silent --show-error --retry 30 --retry-delay 5 --retry-connrefused "$BASE_URL/actuator/health")"
printf '%s' "$health_response" | grep -Eq '"status"[[:space:]]*:[[:space:]]*"UP"'
curl --fail --silent --show-error --output /dev/null "$BASE_URL/front/index.html"
curl --fail --silent --show-error --output /dev/null "$BASE_URL/backend/index.html"

login_response="$(curl --fail --silent --show-error \
  -H 'Content-Type: application/json' \
  -d '{"account":"demo_student","password":"DemoPass123!"}' \
  "$BASE_URL/student/login")"
printf '%s' "$login_response" | grep -Eq '"code"[[:space:]]*:[[:space:]]*0'
printf '%s' "$login_response" | grep -q '"token"'

printf 'Smoke test passed: health, user UI, admin UI and demo login.\n'
