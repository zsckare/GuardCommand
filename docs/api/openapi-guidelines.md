# OpenAPI Guidelines

## Requirements

Every public REST endpoint must document:

- method/path
- summary/description
- authentication
- required Permission when practical
- path/query/header parameters
- request schema
- success response schemas
- error response schemas
- examples for important commands

## Versioning

Breaking API changes require a new major API path such as `/api/v2`.

## CI

CI should validate that the OpenAPI document is syntactically valid and remains synchronized with implementation.

## Shared schemas

Reuse shared definitions for:

- UUID
- pagination
- timestamps
- error envelope
- Employee summary
- Shift summary
- Audit metadata where exposed
