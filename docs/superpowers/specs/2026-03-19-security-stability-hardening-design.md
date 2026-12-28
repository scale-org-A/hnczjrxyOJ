# Security And Stability Hardening Design

**Scope**

Fix five confirmed issues in `hnczjrxy_hoj`:

1. Frontend unsafe HTML rendering and token exposure surface
2. JudgeServer thread-pool task dropping and busy-wait execution
3. Frontend router guard double-`next()` control flow
4. Parent Maven build skipping tests by default
5. Decompiled Druid sources shadowing dependency classes

**Design**

For frontend rendering, keep the existing `vue-dompurify-html` dependency and make safe rendering the default path for common markdown and message content. Restrict raw `v-html` usage to explicitly trusted content only. Keep token handling compatible with the current backend, but reduce the XSS blast radius by centralizing reads/writes and avoiding new direct `localStorage` access points.

For JudgeServer execution, replace silent-drop rejection strategies with backpressure-oriented execution and stop polling `FutureTask` in tight loops. The execution path should either complete or fail deterministically within a bounded wait instead of hanging when a task is dropped.

For routing and build behavior, rewrite navigation guard branches to return immediately after redirects and remove the global `skipTests=true` default so test execution is the default behavior again.

For Druid, delete the decompiled `DruidAbstractDataSource` copies from source trees and rely on the Maven dependency only. This removes classpath ambiguity and makes future upgrades tractable.

**Risks**

- Safe HTML rendering may slightly change formatting for content that previously relied on unsafe tags.
- JudgeServer behavior under saturation may shift from silent loss to explicit waiting/failure, which is desired but observable.
- Existing tests are sparse, so verification will rely on targeted module tests plus build checks.

**Verification**

- Frontend production build
- Targeted JudgeServer/DataBackup Maven tests and compilation
- Search-based verification that risky patterns were removed from touched areas
