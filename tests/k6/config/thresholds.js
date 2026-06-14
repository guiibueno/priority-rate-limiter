export const ThresholdsConfig = {
	common: {
		http_req_duration: ["p(99)<100"],
		http_req_failed: ["rate<0.01"],
	},
};