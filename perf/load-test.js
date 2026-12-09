// NFR-P1: 100 concurrent users, p95 < 200 ms. Usage: BASE_URL=... K6_EMAIL=... K6_PASSWORD=... k6 run perf/load-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';

export const options = {
  stages: [
    { duration: '30s', target: 100 },
    { duration: '2m', target: 100 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_duration: ['p(95)<200'],
    http_req_failed: ['rate<0.01'],
  },
};

const BASE = __ENV.BASE_URL || 'http://localhost:8080';

export function setup() {
  const res = http.post(`${BASE}/api/auth/login`,
    JSON.stringify({ email: __ENV.K6_EMAIL || 'coach@sportivo.com', password: __ENV.K6_PASSWORD || 'Sportivo2026' }),
    { headers: { 'Content-Type': 'application/json' } });
  check(res, { 'login ok': (r) => r.status === 200 });
  const auth = { headers: { Authorization: `Bearer ${res.json('accessToken')}` } };
  const teams = http.get(`${BASE}/api/teams/mine`, auth).json();
  return { auth, teamId: teams.length ? teams[0].id : null };
}

export default function (data) {
  const from = new Date().toISOString();
  const to = new Date(Date.now() + 31 * 86400000).toISOString();
  const calendar = http.get(`${BASE}/api/events?from=${from}&to=${to}`, data.auth);
  check(calendar, { 'calendar 200': (r) => r.status === 200 });
  const events = calendar.json();
  if (events.length) {
    const r = http.get(`${BASE}/api/events/${events[0].id}/availability`, data.auth);
    check(r, { 'availability 200': (x) => x.status === 200 });
  }
  check(http.get(`${BASE}/api/notifications/unread-count`, data.auth), { 'unread 200': (r) => r.status === 200 });
  sleep(1);
}
