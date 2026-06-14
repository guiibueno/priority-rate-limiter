import {check} from 'k6';
import http from 'k6/http';
import { BASE_URL } from "../utils/environment.js";

export default class RateLimit {
  constructor() {
    this.params = {
      headers: {
        'Content-Type': 'application/json',
      },
    };
  }
  
  
  send(flow, key) {    
    const payload = JSON.stringify({
      flow: flow,
      key: key
    });
    
    const response = http.post(
      BASE_URL,
      payload,
      this.params
    );
    
    const body =  response.json();
    
    check(body, {
        'status 200': () => response.status === 200,
    });

    return body
  }
}