# ADR-001: Modular Monolith

Status: Accepted

## Decision

Use a modular monolith for V1.

## Rationale

The system requires strong transactional consistency and realtime coordination but does not initially need independently deployable services. A modular monolith lowers operational complexity while preserving domain boundaries.
