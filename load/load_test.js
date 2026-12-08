import http from 'k6/http';
import { check } from 'k6';
import { uuidv4 } from 'https://jslib.k6.io/k6-utils/1.4.0/index.js';

const BASE  = __ENV.BASE_URL || 'http://localhost:8080';
const CANAL = __ENV.CANAL || 'teste';

export const options = {
  scenarios: {
    espectadores: {
      executor: 'constant-arrival-rate',
      rate: 20,              // 20 espectadores NOVOS por segundo
      timeUnit: '1s',
      duration: '60s',
      preAllocatedVUs: 50,
      maxVUs: 200,
    },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
  },
};

export default function () {
  const res = http.get(`${BASE}/live/${CANAL}/manifest.m3u8?viewerId=${uuidv4()}`);
  check(res, {
    'status 200': (r) => r.status === 200,
    'manifesto tem anúncio': (r) => r.body.includes('/ads/'),
  });
}
