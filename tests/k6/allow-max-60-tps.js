import { expect } from 'https://jslib.k6.io/k6-testing/0.6.1/index.js';
import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';
import { Rate } from 'k6/metrics';
import RateLimit from './requests/rate-limit.request.js'
import { ThresholdsConfig } from "./config/thresholds.js";
import { PRIORITY_1_FLOW_NAME } from "./utils/constants.js";

const rl = new RateLimit();

const thresholds = Object.assign(
	{
        accepted_rate: ['rate<=0.51'],
    },
	ThresholdsConfig.common,
);

const acceptedRate = new Rate('accepted_rate');

export const options = {
    scenarios: {
        ratelimit: {
            executor: 'constant-arrival-rate',
            rate: 120,
            timeUnit: '1s',
            duration: '1m',
            preAllocatedVUs: 50,
            maxVUs: 120,
        },
    },
    thresholds: thresholds,
};

export default function () {
    const body = rl.send(PRIORITY_1_FLOW_NAME, "max_tps_test")

    acceptedRate.add(body.rateLimit.allowed);
}
