import http from "k6/http";
import { check } from "k6";
import { Counter } from "k6/metrics";

// Amazon metrics
const amazonAccepted = new Counter("amazon_accepted");
const amazonRejected = new Counter("amazon_rejected");
const amazonUnexpected = new Counter("amazon_unexpected");

// Flipkart metrics
const flipkartAccepted = new Counter("flipkart_accepted");
const flipkartRejected = new Counter("flipkart_rejected");
const flipkartUnexpected = new Counter("flipkart_unexpected");

// Shopify metrics
const shopifyAccepted = new Counter("shopify_accepted");
const shopifyRejected = new Counter("shopify_rejected");
const shopifyUnexpected = new Counter("shopify_unexpected");

const BASE_URL = __ENV.BASE_URL || "http://localhost:8080";

export const options = {
  scenarios: {
    amazon_load: {
      executor: "constant-vus",
      exec: "testAmazon",
      vus: 20,
      duration: "5s",
    },
    flipkart_load: {
      executor: "constant-vus",
      exec: "testFlipkart",
      vus: 20,
      duration: "5s",
    },
    shopify_load: {
      executor: "constant-vus",
      exec: "testShopify",
      vus: 20,
      duration: "5s",
    },
  },

  thresholds: {
    amazon_unexpected: ["count==0"],
    flipkart_unexpected: ["count==0"],
    shopify_unexpected: ["count==0"],
  },
};

// HTTP 429 is an expected outcome.
http.setResponseCallback(http.expectedStatuses(200, 429));

function executeRequest(channel, accepted, rejected, unexpected) {
  const response = http.post(
    `${BASE_URL}/api/v1/channels/${channel}/inventory-sync`,
  );

  check(response, {
    [`${channel}: status is 200 or 429`]: (res) =>
      res.status === 200 || res.status === 429,
  });

  if (response.status === 200) {
    accepted.add(1);
  } else if (response.status === 429) {
    rejected.add(1);
  } else {
    unexpected.add(1);
  }
}

export function testAmazon() {
  executeRequest("amazon", amazonAccepted, amazonRejected, amazonUnexpected);
}

export function testFlipkart() {
  executeRequest(
    "flipkart",
    flipkartAccepted,
    flipkartRejected,
    flipkartUnexpected,
  );
}

export function testShopify() {
  executeRequest(
    "shopify",
    shopifyAccepted,
    shopifyRejected,
    shopifyUnexpected,
  );
}

// Export the complete aggregated test report.
export function handleSummary(data) {
  return {
    "load-tests/all-channels-summary.json": JSON.stringify(data, null, 2),
  };
}
