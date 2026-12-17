#!/usr/bin/env bash
# Checks a deployed Sportivo (NFR-S4, NFR-R1, ADR-08). Usage:
#   scripts/check-deploy.sh https://sportivo-api.onrender.com https://sportivo.vercel.app
# Prints one line per check and exits with 1 if any check fails.
set -uo pipefail
API="${1%/}"; WEB="${2%/}"
fail=0
ok()  { printf '  \033[32mOK\033[0m    %s\n' "$1"; [ -n "${GITHUB_STEP_SUMMARY:-}" ] && echo "| ✅ | $1 |" >> "$GITHUB_STEP_SUMMARY"; }
bad() { printf '  \033[31mFAIL\033[0m  %s\n' "$1"; [ -n "${GITHUB_STEP_SUMMARY:-}" ] && echo "| ❌ | $1 |" >> "$GITHUB_STEP_SUMMARY"; fail=1; }
check() { if eval "$2"; then ok "$1"; else bad "$1"; fi; }
header() { curl -s -o /dev/null -D - "$@" | tr -d '\r'; }

[ -n "${GITHUB_STEP_SUMMARY:-}" ] && printf '### Deployment check\n\n| | Check |\n|---|---|\n' >> "$GITHUB_STEP_SUMMARY"
echo "API $API"
# the free tier sleeps: the first request can take up to a minute (excluded from NFR-R1)
for _ in $(seq 1 12); do curl -sf -m 10 "$API/actuator/health" >/dev/null && break; sleep 10; done
check "API health is UP"                         "curl -sf '$API/actuator/health' | grep -q '\"UP\"'"
check "API answers over HTTPS (NFR-S4)"          "[[ '$API' == https://* ]]"
check "API sends HSTS (NFR-S4)"                  "header '$API/actuator/health' | grep -qi '^strict-transport-security:'"
check "API hides Swagger UI in production"       "[ \"\$(curl -s -o /dev/null -w '%{http_code}' '$API/swagger-ui.html')\" != 200 ]"
check "API protects data endpoints (401)"        "[ \"\$(curl -s -o /dev/null -w '%{http_code}' '$API/api/teams/mine')\" = 401 ]"
check "CORS allows the front end (NFR-S4)"       "header -X OPTIONS -H 'Origin: $WEB' -H 'Access-Control-Request-Method: POST' '$API/api/auth/login' | grep -qi \"^access-control-allow-origin: $WEB\$\""
check "CORS rejects another origin (NFR-S4)"     "! header -X OPTIONS -H 'Origin: https://evil.example' -H 'Access-Control-Request-Method: POST' '$API/api/auth/login' | grep -qi '^access-control-allow-origin:'"

echo "WEB $WEB"
check "Web answers 200"                          "[ \"\$(curl -s -o /dev/null -w '%{http_code}' '$WEB/')\" = 200 ]"
check "Web routes deep links (/calendar)"        "[ \"\$(curl -s -o /dev/null -w '%{http_code}' '$WEB/calendar')\" = 200 ]"
check "Web sends HSTS and nosniff"               "header '$WEB/' | grep -qi '^strict-transport-security:' && header '$WEB/' | grep -qi '^x-content-type-options: nosniff'"
check "Web forbids framing (X-Frame-Options)"    "header '$WEB/' | grep -qi '^x-frame-options: deny'"
check "Web is installable (manifest)"            "curl -sf '$WEB/manifest.webmanifest' | grep -q '\"Sportivo\"'"
check "Web knows the API URL (VITE_API_BASE_URL)" "curl -sf '$WEB/' | grep -o 'assets/index-[^\"]*\.js' | head -1 | xargs -I{} curl -sf '$WEB/{}' | grep -q '${API#https://}'"

exit $fail
