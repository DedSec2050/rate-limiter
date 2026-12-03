# Rate Limiter

[![Deploy dashboard to GitHub Pages](https://github.com/DedSec2050/rate-limiter/actions/workflows/deploy-dashboard.yml/badge.svg)](https://github.com/DedSec2050/rate-limiter/actions/workflows/deploy-dashboard.yml)

A Java rate-limiter library and a small Spring Boot demo for controlling how
often inventory-sync requests are accepted for external sales channels. The
limiter is checked before a sync request is accepted; this demo illustrates
the decision and does not make an actual external API call.

| 📊 Dashboard | 🔒 Thread-safe | 🎯 Per-channel limits |
| --- | --- | --- |
| [View the deployed k6 summary](https://dedsec2050.github.io/rate-limiter/) | Synchronized fixed-window checks | Independent quota for each channel |

## What is included

- **Java 25 target** and **Maven** multi-module build.
- **`rate-limiter-core`**: a small `RateLimiter` interface, a
  `FixedWindowRateLimiter` implementation, and a registry that keeps
  independent limiters by channel.
- **`rate-limiter-demo`**: a Spring MVC endpoint that checks the selected
  channel's limiter and returns HTTP `200` when accepted or `429` when
  rejected.
- **JUnit 5** tests run by Maven Surefire.
- An optional **k6** HTTP load-test script.

The demo configures independent limits of 5 requests/second for `amazon`,
10 for `flipkart`, and 8 for `shopify`. These are sample values in
`RateLimiterConfig`; they are not loaded from external configuration.

## Project structure

```text
.
├── .github/workflows/deploy-dashboard.yml
└── eshopbox-rate-limiter/
    ├── pom.xml
    ├── rate-limiter-core/
    │   ├── pom.xml
    │   └── src/
    │       ├── main/java/com/eshopbox/limiter/
    │       │   ├── RateLimiter.java
    │       │   ├── RateLimiterRegistry.java
    │       │   └── implementation/FixedWindowRateLimiter.java
    │       └── test/java/com/eshopbox/limiter/
    │           ├── RateLimiterRegistryTest.java
    │           └── implementation/FixedWindowRateLimiterTest.java
    ├── rate-limiter-demo/
    │   ├── pom.xml
    │   └── src/main/
    │       ├── java/com/eshopbox/demo/
    │       │   ├── RateLimiterApplication.java
    │       │   ├── config/RateLimiterConfig.java
    │       │   ├── controller/InventorySyncController.java
    │       │   └── service/InventorySyncService.java
    │       └── resources/application.properties
    ├── dashboard/
    │   ├── index.html
    │   ├── app.js
    │   └── style.css
    └── load-tests/
        ├── all-channels-summary.json
        └── rate-limit-test.js
```

## Algorithm: fixed window

Each `FixedWindowRateLimiter` has a configured limit, a request counter, and
the start time of its current one-second window. It uses `System.nanoTime()`
to measure elapsed time:

1. When `allowRequest()` is called, check whether at least one second has
   elapsed since the current window began.
2. If so, start a new window and reset its counter to zero.
3. If the counter has reached the configured limit, reject the request.
4. Otherwise, increment the counter and accept the request.

```text
allowRequest()
     |
     v
Has one second elapsed?
   | yes                 | no
   v                     |
Reset count to 0          |
Set new window start      |
   |_____________________/
     |
     v
count >= limit?
   | yes                 | no
   v                     v
Reject (false)      Increment count
                          |
                          v
                    Accept (true)
```

The method is `synchronized`, so checking/resetting the window and checking
and incrementing the counter happen as one mutually exclusive operation for
that limiter instance. Concurrent callers therefore cannot all observe an
available slot and collectively exceed the limit within the same window.

Each channel has its own limiter instance, stored in a concurrent registry.
Requests for one channel do not consume another channel's quota.

## Assumptions and limitations

The specification asks for a configurable maximum per second but does not
define the window boundary or prescribe a rate-limiting algorithm. This
implementation interprets that as a **fixed one-second window**, beginning
when each limiter is created and reset when a later call observes that the
window has expired. It is not aligned to calendar-second boundaries.

A fixed window can allow a boundary burst: up to `N` requests may be accepted
near the end of one window and another `N` near the start of the next. Thus it
does **not** guarantee at most `N` requests in every possible rolling
one-second interval. If that stricter guarantee is required, a sliding-window
or token-bucket design should be considered.

For example, with a limit of 5, five requests just before a window expires
may be followed by five more as soon as the next request notices that the
window has expired and resets the count. The counter reset begins a new
allowance; it does not smooth traffic across the boundary.

Other assumptions:

- Requests over the limit are rejected immediately; they are not queued or
  retried.
- A limit of zero rejects all requests. A negative limit is invalid and
  throws `IllegalArgumentException`.
- State is in memory and local to one JVM. Running multiple application
  instances gives each instance its own quota; this implementation does not
  enforce a shared cluster-wide limit.
- The registry and limiter instances are created in the demo's Spring
  application context and remain shared for that application instance.

## Tests

Run the core module's tests from the repository root:

```bash
cd eshopbox-rate-limiter
mvn -pl rate-limiter-core clean test
```

The tests cover:

- Accepting requests up to the configured limit and rejecting subsequent
  requests.
- Resetting the counter after a window expires.
- Zero and negative limits.
- Concurrent callers contending for one limiter, verifying that the number
  accepted does not exceed the configured limit.
- Registry behavior: retrieving limiters, keeping channels independent,
  rejecting duplicate registrations, and validating channel names.

The latest run of the command above completed successfully: **11 tests, no
failures or errors**.

## Optional HTTP load test

The k6 script sends requests to the demo endpoint with 20 virtual users for
five seconds. It records accepted (`200`) and rejected (`429`) requests and
sets a threshold that fails if any other response status is observed.

With the demo application running on port 8080, run:

```bash
cd eshopbox-rate-limiter
k6 run load-tests/rate-limit-test.js
```

You can override the URL and channel:

```bash
cd eshopbox-rate-limiter && BASE_URL=http://localhost:8080 CHANNEL=amazon k6 run load-tests/rate-limit-test.js
```

The load test is an HTTP smoke/load test; its threshold checks for unexpected
HTTP statuses. The deterministic unit test is what asserts the concurrency
limit for a single limiter instance.

## Load-test dashboard

The static dashboard reads `load-tests/all-channels-summary.json` and displays
the recorded run overview and per-channel accepted, rejected, and unexpected
request metrics. It is a report viewer, not a live monitoring page.

### GitHub Pages deployment

The repository workflow at `.github/workflows/deploy-dashboard.yml` validates
the dashboard assets and summary JSON, then publishes them to GitHub Pages.
It runs when dashboard or summary files change on `main`, and can also be
started manually from the Actions tab. The workflow places the dashboard at
the Pages site root and the summary at `load-tests/all-channels-summary.json`.

To enable deployment, open the repository's **Settings → Pages** and set the
build and deployment source to **GitHub Actions**. After the workflow
completes, visit the [deployed dashboard](https://dedsec2050.github.io/rate-limiter/).
The dashboard shows the saved k6 summary included in the repository; it updates
when the summary file is refreshed and the Pages workflow deploys again.
