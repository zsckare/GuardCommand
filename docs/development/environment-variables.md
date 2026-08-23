# Environment Variables

Representative configuration:

```text
APP_ENV
APP_PORT

DATABASE_URL
DATABASE_USER
DATABASE_PASSWORD

OIDC_ISSUER
OIDC_AUDIENCE
OIDC_CLIENT_ID

S3_ENDPOINT
S3_REGION
S3_BUCKET
S3_ACCESS_KEY
S3_SECRET_KEY

WEB_ORIGIN
MOBILE_DEEP_LINK_SCHEME
```

Do not commit real credentials.

Production values should be supplied through the deployment platform's secret/configuration mechanism.
