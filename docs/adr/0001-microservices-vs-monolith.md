# ADR-0001: Microservices vs Modular Monolith

## Status
Proposed

## Context
We are building FoodRush, a food delivery platform modelled on Swiggy.

Constraints:
- Team of two engineers, no production users or traffic yet.
- Development machine has 8 GB RAM, shared with the OS, IDE and browser.
- Only free and open-source tooling is used (see ADR-0002).
- The primary goal is learning how large-scale backend systems are designed:
  caching, idempotency, event-driven design, sagas, resilience and observability.

For a two-person team with no users, a modular monolith is the pragmatic
choice and what most companies would pick. However, the distributed-system
patterns we want to learn (saga, outbox, idempotent consumers, circuit
breakers, distributed tracing) only exist when services are separated by a
network. A monolith would let us avoid exactly the problems we want to learn.

## Decision
We will build a small set of microservices (API Gateway, Identity, Catalog,
Cart, Order, Payment, Delivery, Notification) in a single Maven monorepo.

- Each service owns its own database and never queries another service's data.
- Services communicate through REST for queries and Kafka for events.
- Service count is kept deliberately low to suit a two-person team.

## Alternatives Considered
**Modular monolith:** a single deployable with strict module boundaries.
Simpler to build, run and debug, and uses far less RAM. Rejected because it
removes the distributed-system problems that are the purpose of this project.
Module boundaries designed here would still make a later split easier.

**Many fine-grained microservices (10+):** rejected as unmanageable for two
people and too heavy for an 8 GB machine.

## Consequences

**Benefits**
- Hot paths can scale independently (for example catalog reads versus order
  writes). We will verify this with k6 load tests.
- Failure isolation is possible, but only if we build it in: timeouts,
  circuit breakers and asynchronous events. It is not automatic.
- Clear ownership boundaries make each service easier to reason about.

**Costs and risks**
- No cross-service transactions, so we must accept eventual consistency and
  implement saga and outbox patterns.
- Network calls can fail or be slow. Mitigation: Resilience4j timeouts,
  retries and circuit breakers.
- Debugging a request across services is harder. Mitigation: correlation IDs
  and distributed tracing (OpenTelemetry).
- Local development is heavy on 8 GB RAM. Mitigation: one shared Postgres
  container with separate databases, infrastructure in Docker while services
  run from the IDE, Docker Compose profiles, and a 3 GB WSL2 cap.
- More build, deployment and testing overhead than a monolith. Mitigation:
  shared parent POM, one CI pipeline and Testcontainers-based tests.