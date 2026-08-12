# ADR 0002: Kafka Streams risk decisions

- Status: accepted
- Date: 2026-08-11

Booked transfers are published with a transactional outbox. Kafka Streams uses
`exactly_once_v2` processing to evaluate deterministic rules and writes a risk
decision topic. Decision IDs are derived from the source event ID, so an
at-least-once outbox redelivery remains idempotent at the database consumer.
