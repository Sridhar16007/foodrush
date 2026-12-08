# ADR-0002: Free and Open-Source Tooling Stack

## Status
Proposed

## Context
FoodRush is a learning project with no budget. Every tool we use must be free,
and must run on a development machine with 8 GB RAM. We still want the
technologies and patterns to match what companies use in production, so that
the skills transfer.

## Decision
We use free or open-source equivalents wherever a typical enterprise stack
would use a paid or cloud-managed product.

| Typical paid choice | Our choice | Notes |
|---|---|---|
| AWS services (S3, SQS) | LocalStack Community, MinIO | Same SDK code, local endpoint |
| Managed Kafka (Confluent) | Apache Kafka, KRaft mode | Single broker, no Zookeeper |
| Elasticsearch / Algolia | PostgreSQL full-text search with pg_trgm | OpenSearch later if RAM allows |
| Google Maps | OpenStreetMap + Leaflet | Redis GEO logic is unchanged |
| Payment gateway | Own mock gateway, optionally Razorpay test mode | |
| Email / SMS / push | Mailpit, mocked SMS and push | |
| Datadog / New Relic | Prometheus, Grafana, Loki, Tempo, OpenTelemetry | |
| BlazeMeter / JMeter Cloud | k6 (open source) | |
| Paid CI | GitHub Actions (free for public repos) | |
| IntelliJ Ultimate | IntelliJ Community or VS Code | |
| Cloud Kubernetes | kind or minikube, only at the end | Optional |

## Alternatives Considered
**Use paid or cloud-managed services with free trials:** rejected. Trials
expire, and surprise cloud bills are a real risk for a personal project.

**Use cloud free tiers (AWS, GCP) directly:** rejected for core development.
Free tiers have limits and expiry dates, and misconfiguration can incur
charges. We may use Oracle Cloud Always Free later for an optional demo deploy.

**Skip the substitutes and mock everything in code:** rejected. Running real
Kafka, Redis and Postgres teaches real behaviour such as ordering, partitions,
and transactions that in-memory fakes hide.

## Consequences

**Benefits**
- Zero cost, and no risk of unexpected bills.
- Open-source tools like Kafka, Postgres, Redis, Prometheus and Grafana are
  the same ones used in industry, so the experience transfers directly.
- Everything runs locally and offline, which makes setup reproducible.

**Costs and risks**
- **Mock payment gateway:** it does not teach webhook signature verification,
  PCI concerns, or real-world gateway failures like delayed callbacks.
  Mitigation: simulate delays, failures and duplicate callbacks in our mock,
  and optionally integrate Razorpay test mode.
- **LocalStack Community:** behaviour does not match real AWS exactly, and some
  services are only in the paid tier. Mitigation: use only the services we
  need and keep AWS-specific code behind an interface.
- **pg_trgm instead of Elasticsearch:** weaker relevance ranking and less
  scalable search. Mitigation: accept it for the MVP, and document the
  migration path to OpenSearch.
- **OpenStreetMap:** public tile servers have usage limits and are not meant
  for heavy traffic. Mitigation: fine for development and demos.
- **Local observability stack:** Prometheus, Grafana, Loki and Tempo together
  are heavy on 8 GB. Mitigation: Docker Compose profiles, started only when
  needed (Sprint 7).
- **Local k6 results are not production numbers:** they depend on our laptop.
  Mitigation: compare before and after on the same machine and report relative
  improvement, not absolute capacity.
- **Free tiers can change:** licensing or pricing of a tool may change.
  Mitigation: stick to widely adopted open-source projects, and record any
  swaps in a new ADR.