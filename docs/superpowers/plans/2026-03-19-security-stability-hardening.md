# Security And Stability Hardening Implementation Plan

> **For agentic workers:** REQUIRED: Use superpowers:subagent-driven-development (if subagents available) or superpowers:executing-plans to implement this plan. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Remove the confirmed XSS, concurrency, routing, build, and classpath risks without expanding scope.

**Architecture:** Keep the current stack and patterns, but tighten unsafe boundaries. Frontend changes stay localized to rendering/storage/routing entry points; backend changes stay localized to JudgeServer execution utilities, Maven build config, and duplicated source cleanup.

**Tech Stack:** Vue 2, vue-dompurify-html, axios, Spring Boot 2.2, Maven, JUnit, Java concurrent utilities

---

## Chunk 1: Frontend Hardening

### Task 1: Safe rendering defaults
- [ ] Audit all confirmed unsafe `v-html` usages in touched files.
- [ ] Route markdown and message rendering through sanitized paths by default.
- [ ] Keep only explicitly trusted content on raw rendering paths, if any remain.
- [ ] Run frontend build to catch template/runtime issues.

### Task 2: Router guard control flow
- [ ] Refactor `router.beforeEach` so every branch exits exactly once.
- [ ] Verify redirects and access checks still preserve current behavior.
- [ ] Re-run frontend build.

## Chunk 2: Backend Stability

### Task 3: JudgeServer thread-pool behavior
- [ ] Replace silent-drop rejection with deterministic backpressure/failure.
- [ ] Replace busy-wait `FutureTask` polling with bounded blocking waits.
- [ ] Add or update focused tests where practical.
- [ ] Run JudgeServer targeted tests/compile.

### Task 4: Maven and classpath cleanup
- [ ] Remove parent `skipTests=true`.
- [ ] Delete duplicated decompiled Druid source files.
- [ ] Run targeted Maven verification to confirm dependency-based resolution still works.

## Chunk 3: Final Verification

### Task 5: End-to-end checks
- [ ] Search touched files for residual unsafe patterns that should be gone.
- [ ] Run frontend build and selected Maven tests again.
- [ ] Summarize any remaining known gaps explicitly.
