import http from 'k6/http';
import {check, sleep} from 'k6';

export const options = {
    vus: 10,
    duration: '30s',
    thresholds: {
        http_req_duration: ['p(95)<500'],
        http_req_failed: ['rate<0.01'],
    },
};

const BASE_URL = __ENV.BASE_URL || 'http://localhost:8080';
const CURRENCY_PAIRS = [
    {from: 'USD', to: 'EUR'},
    {from: 'USD', to: 'GBP'},
    {from: 'EUR', to: 'GBP'},
    {from: 'GBP', to: 'USD'},
];

function generateDealId() {
    return `FX-${Date.now()}-${Math.random().toString(36).substring(7)}`;
}

function getRandomCurrencyPair() {
    return CURRENCY_PAIRS[Math.floor(Math.random() * CURRENCY_PAIRS.length)];
}

export default function () {
    const currencyPair = getRandomCurrencyPair();

    const payload = JSON.stringify([
        {
            dealUniqueId: generateDealId(),
            fromCurrencyCode: currencyPair.from,
            toCurrencyCode: currencyPair.to,
            dealTimestamp: new Date().toISOString().slice(0, 19),
            dealAmount: (Math.random() * 10000 + 100).toFixed(2),
        },
    ]);

    const response = http.post(`${BASE_URL}/api/v1/deals`, payload, {
        headers: {'Content-Type': 'application/json'},
    });

    check(response, {
        'status is 200': (r) => r.status === 200,
        'deal imported': (r) => JSON.parse(r.body).status === 'SUCCESS',
    });

    sleep(0.1);
}
