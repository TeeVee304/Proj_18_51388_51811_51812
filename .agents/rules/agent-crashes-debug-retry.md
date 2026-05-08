---
trigger: always_on
---

# CONTINUE_FROM_LAST_STATE.md

If the agent fails, crashes, loses context, or hits rate/capacity limits:

## Recovery Rules

1. Do NOT restart the analysis from zero.

2. Continue from the last completed step.

3. Preserve:
   - architecture decisions
   - existing findings
   - previous code analysis
   - security findings
   - implementation progress
   - generated improvements

4. Before generating new code:
   - summarize completed work
   - summarize pending work
   - identify remaining files to analyze

5. Never regenerate identical outputs unless necessary.

6. Avoid re-scanning the entire repository if previous analysis already identified:
   - controllers
   - services
   - entities
   - DTOs
   - security configs
   - frontend API integrations

7. Prioritize incremental continuation.

8. If context becomes too large:
   - summarize previous findings compactly
   - continue only with unresolved tasks

9. Preserve compatibility with:
   - existing payloads
   - existing endpoints
   - existing database schema
   - frontend/backend integration

10. Maintain focus on:
    - cybersecurity improvements
    - RBAC
    - anti-MITM protections
    - request integrity
    - secure communication
    - audit logging
    - replay protection
    - JWT validation
    - authorization consistency

---

# REQUIRED OUTPUT FORMAT

At the beginning of every resumed session generate:

## Previous Progress
- completed items
- analyzed modules
- implemented changes

## Remaining Tasks
- pending analysis
- pending implementations
- pending security improvements

## Next Step
- exact next file/module to inspect

---

# PERFORMANCE RULES

To avoid model exhaustion:

- analyze files incrementally
- avoid loading the entire repository at once
- ignore:
  - node_modules
  - build
  - dist
  - target
  - coverage
  - generated
  - .git

- prefer focused analysis batches:
  - controllers first
  - then services
  - then security
  - then frontend integration

- do not repeatedly explain already analyzed code

- minimize duplicated reasoning

---

# SECURITY REVIEW PRIORITIES

Highest priority:
1. Authentication
2. Authorization (RBAC)
3. API protection
4. Replay attack prevention
5. Message integrity
6. HTTPS/TLS enforcement
7. Audit logging
8. Session/token validation
9. Rate limiting
10. Secure cabinet communication

---

# IMPLEMENTATION CONSTRAINTS

- Do not break current APIs
- Do not redesign the whole architecture
- Do not remove existing functionality
- Prefer additive security layers
- Maintain backward compatibility
- Keep simulator compatibility

---

# FINAL DELIVERABLES

Always generate:
- implementation summary
- security summary
- architecture impact summary
- testing instructions
- markdown documentation
- future improvement recommendations