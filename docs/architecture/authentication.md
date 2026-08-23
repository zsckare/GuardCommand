# Authentication Architecture

## Identity model

Employee is both workforce identity and application user identity.

There is no separate `users` table in V1.

## Identity provider

Authentication uses an OIDC-compatible external provider.

Possible providers include Auth0, Okta, Azure AD, or Keycloak.

## Flow

```text
Client
→ OIDC Login
→ Access Token
→ Ktor
→ Validate issuer/signature/audience/expiration
→ Resolve token subject to Employee
→ Resolve Company context
```

## Employee mapping

Employee contains an external `auth_subject` or equivalent identity-provider key.

An externally valid identity is not sufficient for access: Employee access status must also permit application use.

## Tokens

Clients send:

```http
Authorization: Bearer <access-token>
```

Tokens must never be logged.

## Logout/refresh

Refresh/logout behavior follows the selected OIDC provider. Mobile/web clients own local session lifecycle; backend resources always validate access tokens.
