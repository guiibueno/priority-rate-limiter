import http from 'k6/http';
import { check } from 'k6';
import { Counter, Rate } from 'k6/metrics';
import { scenario as execScenario } from 'k6/execution';
import RateLimit from './requests/rate-limit.request.js'
import { ThresholdsConfig } from "./config/thresholds.js";
import { PRIORITY_1_FLOW_NAME, PRIORITY_2_FLOW_NAME, PRIORITY_3_FLOW_NAME } from "./utils/constants.js";

// Each `key` is its own independent rate-limit bucket (hashed with `{key}`
// so it lands on a single Redis Cluster node/slot). This test runs several
// distinct keys concurrently - simulating several downstream
// resources/routes protected by this service at the same time - to verify
// that:
//
// - Each key's 60 TPS cap is enforced independently (no cross-key leakage).
// - The service behaves correctly when concurrent traffic is spread across
//   multiple hash slots, which is what allows Redis Cluster to actually
//   scale this workload horizontally.

const NUM_KEYS = 8;
const PER_KEY_RATE = 90; // 1.5x the 60 TPS global cap, so each key sees some denials.
const DURATION = '40s';

const rl = new RateLimit();

const totalReqs = new Counter('total_reqs');
const accepted = new Counter('accepted');
const acceptedRate = new Rate('accepted_rate');

const scenarios = {};
const thresholds = Object.assign({}, ThresholdsConfig.common);

for (let i = 0; i < NUM_KEYS; i++) {
    const scenarioName = `key_${i}`;

    scenarios[scenarioName] = {
        executor: 'constant-arrival-rate',
        exec: 'sendForKey',
        rate: PER_KEY_RATE,
        timeUnit: '1s',
        duration: DURATION,
        preAllocatedVUs: 30,
        maxVUs: 90,
    };

    // Each key is rate-limited to 60 TPS out of PER_KEY_RATE requested, i.e.
    // ~66.7% acceptance. If keys interfered with each other (e.g. hashing
    // into the same bucket or sharing state), this ratio would drift well
    // outside this band for some keys.
    thresholds[`accepted_rate{key:${scenarioName}}`] = ['rate>=0.55', 'rate<=0.80'];
}

export const options = {
    scenarios: scenarios,
    thresholds: thresholds,
};

function randomFlow() {
    const flows = [PRIORITY_1_FLOW_NAME, PRIORITY_2_FLOW_NAME, PRIORITY_3_FLOW_NAME];
    return flows[Math.floor(Math.random() * flows.length)];
}

export function sendForKey() {
    const keyName = execScenario.name;
    const key = `multi_key_test_${keyName}`;
    const flow = randomFlow();

    const body = rl.send(flow, key);
    const tags = { key: keyName };

    totalReqs.add(1, tags);
    if (body.rateLimit.allowed) {
        accepted.add(1, tags);
    }
    acceptedRate.add(body.rateLimit.allowed, tags);
}
