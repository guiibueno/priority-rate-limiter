import { expect } from 'https://jslib.k6.io/k6-testing/0.6.1/index.js';
import http from 'k6/http';
import { check } from 'k6';
import { Counter } from 'k6/metrics';
import { Rate } from 'k6/metrics';
import RateLimit from './requests/rate-limit.request.js'
import { ThresholdsConfig } from "./config/thresholds.js";
import { PRIORITY_1_FLOW_NAME, PRIORITY_2_FLOW_NAME, PRIORITY_3_FLOW_NAME } from "./utils/constants.js";

const rl = new RateLimit();

const totalReqs = new Counter('total_reqs');
const acceptedP1 = new Counter('accepted_p1');
const acceptedRateP1 = new Rate('accepted_rate_p1');
const acceptedP2 = new Counter('accepted_p2');
const acceptedRateP2 = new Rate('accepted_rate_p2');
const acceptedP3 = new Counter('accepted_p3');
const acceptedRateP3 = new Rate('accepted_rate_p3');

const thresholds = Object.assign(
    {
        accepted_rate_p1: ['rate>=0.60'],
        accepted_rate_p2: ['rate>=0.30'],
        accepted_rate_p3: ['rate<=0.01'],
    },
    ThresholdsConfig.common,
);

export const options = {
    scenarios: {
        ratelimit: {
            executor: 'constant-arrival-rate',
            rate: 180,
            timeUnit: '1s',
            duration: '1m',
            preAllocatedVUs: 60,
            maxVUs: 180,
        },
    },
    thresholds: thresholds,
};

function randomFlow() {
    const flows = [PRIORITY_1_FLOW_NAME, PRIORITY_2_FLOW_NAME, PRIORITY_3_FLOW_NAME];
    return flows[Math.floor(Math.random() * flows.length)];
}

export default function () {
    const flow = randomFlow();
    
    const body = rl.send(flow, "priority_online_test")
    totalReqs.add(1);
    
    switch (flow) {
        case PRIORITY_1_FLOW_NAME:
        if(body.rateLimit.allowed){
            acceptedP1.add(1);
        }
        acceptedRateP1.add(body.rateLimit.allowed);
        break;
        case PRIORITY_2_FLOW_NAME:
        if(body.rateLimit.allowed){
            acceptedP2.add(1);
        }
        acceptedRateP2.add(body.rateLimit.allowed);
        break;
        case PRIORITY_3_FLOW_NAME:
        if(body.rateLimit.allowed){
            acceptedP3.add(1);
        }
        acceptedRateP3.add(body.rateLimit.allowed);
        break;
    }
}