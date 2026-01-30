/**
 * K6 load test: 1,000 concurrent users trying to book from 50 tickets (Phase 1 oversell demo).
 * Run: k6 run load-test/oversell.js
 * Against gateway: k6 run -e BASE_URL=http://localhost:8080 load-test/oversell.js
 * Against booking direct: k6 run -e BASE_URL=http://localhost:8081 load-test/oversell.js
 *
 * Phase 1: Expect overselling (e.g. 55–105 reservations for 50 tickets).
 * Phase 2/3: Expect exactly 50 reservations.
 */
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8081';
const VUS = 1000;
const DURATION = '30s';

export const options = {
  scenarios: {
    constant_load: {
      executor: 'constant-vus',
      vus: VUS,
      duration: DURATION,
      startTime: '0s',
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.1'],
    http_req_duration: ['p(95)<5000'],
  },
};

export default function () {
  const url = `${BASE_URL}/api/book-ticket`;
  const payload = JSON.stringify({
    eventId: 1,
    userId: `user-${__VU}-${__ITER}`,
  });
  const params = {
    headers: { 'Content-Type': 'application/json' },
  };
  const res = http.post(url, payload, params);
  check(res, { 'status is 200': (r) => r.status === 200 });
  sleep(0.1);
}
