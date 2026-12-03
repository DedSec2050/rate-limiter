import http from "k6/http";
import { check } from "k6";
import { Counter } from "k6/metrics";

const acceptedRequests = new Counter("rate_limit_accepted");
const rejectedRequests = new Counter("rate_limit_rejected");
const unexpectedResponses = new Counter("unexpected_responses");

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";
const CHANNEL = __ENV.CHANNEL || "amazon";

export const options = {
  vus: 20,
  duration: "5s",

  thresholds: {
    unexpected_responses: ["count==0"],
  },
};

// HTTP 429 is an expected outcome, not a test failure.
http.setResponseCallback(http.expectedStatuses(200, 429));

export default function () {
  const response = http.post(
    `${BASE_URL}/api/v1/channels/${CHANNEL}/inventory-sync`,
  );

  const validResponse = check(response, {
    "status is 200 or 429": (res) => res.status === 200 || res.status === 429,
  });

  if (response.status === 200) {
    acceptedRequests.add(1);
  } else if (response.status === 429) {
    rejectedRequests.add(1);
  } else {
    unexpectedResponses.add(1);
  }
}
