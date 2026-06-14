import { expect } from 'https://jslib.k6.io/k6-testing/0.6.1/index.js';
import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';
import { Rate } from 'k6/metrics';
import RateLimit from './requests/rate-limit.request.js'
import { ThresholdsConfig } from "./config/thresholds.js";
import { PRIORITY_3_FLOW_NAME } from "./utils/constants.js";

const rl = new RateLimit();

const acceptedRate = new Rate('accepted_rate');

const thresholds = Object.assign(
    {
        accepted_rate: ['rate==1.00'],
    },
    ThresholdsConfig.common,
);

export const options = {
    scenarios: {
        ratelimit: {
            executor: 'constant-arrival-rate',
            rate: 60,
            timeUnit: '1s',
            duration: '1m',
            preAllocatedVUs: 60,
            maxVUs: 60,
        },
    },
    thresholds: thresholds,
};

export default function () {
    const body = rl.send(PRIORITY_3_FLOW_NAME, "borrowing_tokens_test")

    acceptedRate.add(body.rateLimit.allowed);
}