# Interview Readiness — Emergency Dispatch System

This document explains the key technical decisions in the prototype and provides concise answers for common interview questions.

---

## 1. Key Architecture Decisions

### Schema design
- **Core entities:** `User`, `Ambulance`, `Hospital`, `EmergencyIncident`, `DispatchAssignment`, `IncidentStatusHistory`, `Capability`
- **Why separate `DispatchAssignment` from `EmergencyIncident`?** An incident can be reassigned after rejection. Assignments are versioned objects with their own lifecycle (`PENDING` → `ACCEPTED` → `COMPLETED`/`REJECTED`), while the incident tracks the overall emergency.
- **Why `IncidentStatusHistory`?** Every status change is auditable — who changed it, when, and why. Critical for dispatch accountability in interviews.
- **User linkage:** Drivers link to an `Ambulance`; hospital staff link to a `Hospital`. This enables row-level scoping without complex permission tables.


### Dispatch algorithm (Phase 3)
1. Filter ambulances where `status = AVAILABLE`
2. Filter by required capability (e.g. ALS, ICU)
3. Calculate Haversine distance from ambulance GPS to incident location
4. Rank by distance ascending; return top match + alternatives

**Why Haversine?** Deterministic, explainable, no external API needed. Good for a demo; production would add traffic/ETA APIs.

### Status state machine (Phase 2)
Transitions are validated in `IncidentStatusTransitionService` using an explicit `EnumMap<IncidentStatus, Set<IncidentStatus>>`. Invalid jumps throw `400 Bad Request`.

```
REPORTED → ASSIGNED → DRIVER_ACCEPTED → EN_ROUTE_TO_SCENE → ARRIVED_AT_SCENE
→ PATIENT_PICKED_UP → EN_ROUTE_TO_HOSPITAL → ARRIVED_AT_HOSPITAL
→ PATIENT_HANDED_OVER → COMPLETED
```

Exception paths: `REJECTED` → `REASSIGNED`, any active state → `CANCELLED`.

### JWT authentication flow (Phase 5)
1. `POST /api/auth/login` → returns JWT + user profile
2. Client stores token in `localStorage`, sends `Authorization: Bearer <token>` on every request
3. `JwtAuthFilter` validates token, loads `UserPrincipal` into Spring Security context
4. `@PreAuthorize("hasRole('DISPATCHER')")` enforces role checks per endpoint
5. Drivers/hospital staff only see data scoped to their ambulance/hospital

**Why JWT?** Stateless, standard for REST APIs, easy to demo across multiple browser tabs/roles.

### WebSocket real-time updates (Phase 10)
- STOMP over SockJS at `/ws`
- Topics: `/topic/incidents`, `/topic/ambulances`, `/topic/driver/{ambulanceId}`, `/topic/hospital/{hospitalId}`
- `NotificationService` broadcasts on every status change and ambulance location update
- Dispatcher dashboard subscribes to incidents + ambulances for live fleet view

---

## 2. Role Workflows (Demo Script)

| Step | Role | Action |
|------|------|--------|
| 1 | Dispatcher | Login → Report incident |
| 2 | Dispatcher | Get recommendation → Assign ambulance |
| 3 | Dispatcher | Select destination hospital |
| 4 | Driver | Accept assignment → Progress through scene statuses |
| 5 | Driver | En route to hospital → Arrived at hospital |
| 6 | Hospital | Accept incoming patient |
| 7 | Hospital | Confirm handover → Incident COMPLETED |

Demo accounts: `dispatcher`/`dispatch123`, `driver1`/`driver123`, `hospital1`/`hospital123`

---

## 3. Common Interview Questions

**Q: Why not use a rules engine for status transitions?**
A: The state machine has ~12 states with predictable transitions. An explicit map is easier to test, debug, and explain in an interview than Drools or a workflow engine.

**Q: How would you scale this?**
A: Stateless API behind a load balancer; PostgreSQL with read replicas; Redis for session/WebSocket fan-out; separate dispatch service for the recommendation algorithm; message queue (Kafka) for incident events.

**Q: What if no ambulance is available?**
A: The recommendation endpoint returns an empty/error response. Dispatcher can wait, cancel, or manually override when one becomes available.

**Q: How do you prevent a driver from seeing other drivers' data?**
A: `DriverService` checks `assignment.ambulance.id == driver.ambulanceId` on every operation. Endpoints are `@PreAuthorize("hasRole('DRIVER')")`.

**Q: Why PostgreSQL over MongoDB?**
A: Relational data with foreign keys (incident → hospital, assignment → ambulance), ACID transactions for status transitions, and JPA/Hibernate fit the Spring stack.

**Q: How is hospital notification handled?**
A: When a dispatcher selects a hospital, `NotificationService.notifyHospitalUpdate()` pushes to `/topic/hospital/{id}`. Hospital staff UI subscribes and refreshes. Accept/handover are REST endpoints with ownership checks.

**Q: What would you add for production?**
A: Real 108 telephony integration, actual GPS hardware, hospital HL7/FHIR integration, rate limiting, audit logging, HTTPS, secret management, integration tests, and CI/CD.

---

## 4. API Quick Reference

| Endpoint | Role | Purpose |
|----------|------|---------|
| `POST /api/auth/login` | All | Authenticate |
| `POST /api/incidents` | Dispatcher | Create incident |
| `GET /api/incidents/{id}/recommendation` | Dispatcher | Nearest ambulance |
| `POST /api/incidents/{id}/assign` | Dispatcher | Assign ambulance |
| `PATCH /api/incidents/{id}/hospital` | Dispatcher | Select hospital |
| `POST /api/driver/assignments/{id}/accept` | Driver | Accept assignment |
| `PATCH /api/driver/assignments/{id}/incident-status` | Driver | Progress status |
| `POST /api/hospital-staff/incidents/{id}/handover` | Hospital | Complete incident |

Full lifecycle demo: `backend/scripts/phase7-lifecycle-demo.http`
