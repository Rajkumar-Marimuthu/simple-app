# Simple App

A Spring Boot application using Java 25, Gradle, Spring MVC, Spring Security, and Actuator.

## Requirements

- JDK 25

## Run locally

Set the required credentials in your environment, then start the application:

```sh
export APP_SECURITY_USER_USERNAME='your-username'
export APP_SECURITY_USER_PASSWORD='your-password'
./gradlew bootRun
```

Both variables are required; the application does not provide default credentials and
will fail to start if either is missing or blank. Do not commit credentials to the
repository.

All requests require authentication. The app supports HTTP Basic and form login.
The configured password is BCrypt-encoded.

## Customer API

The OpenAPI 3 contract is at `src/main/resources/openapi/customer-api-v1.yaml`.
It defines:

- `POST /api/v1/customers` to create a customer with a required `name` and
  `email`; success returns `201 Created`, the customer, and a `Location` header.
- `GET /api/v1/customers/{customerId}` to retrieve a customer by UUID.

The pinned OpenAPI Generator Gradle plugin (7.28.0) generates the API interface
and DTOs from this contract at build time into
`build/generated/openapi/src/main/java`. Do not edit generated files; update the
contract and run `./gradlew openApiGenerate` instead. A clean build regenerates
these sources automatically. The handwritten controller adapts generated API
types to the application service and customer domain model.
The generator build classpath pins patched Handlebars and Guava versions to
override vulnerable transitive versions declared by the generator.

Swagger UI is available at `http://localhost:8080/swagger-ui/index.html`, and the
canonical YAML contract is served at `http://localhost:8080/v3/api-docs.yaml`.
Both endpoints require the configured HTTP Basic credentials. Swagger UI reads
the canonical contract directly; the generated `/v3/api-docs` document is
disabled to avoid a second contract that could drift from the YAML source.

State-changing requests require a CSRF token as well as HTTP Basic credentials.
First call `GET /csrf`, preserving its session cookie; the response includes
`token` and `headerName`. With `jq` installed and the credential environment
variables exported as above, this `curl` example retrieves and submits a token
without printing it:

```sh
cookie_jar=$(mktemp)
csrf_response=$(curl --fail --silent --show-error \
  --user "$APP_SECURITY_USER_USERNAME:$APP_SECURITY_USER_PASSWORD" \
  --cookie-jar "$cookie_jar" \
  http://localhost:8080/csrf)
csrf_header=$(printf '%s' "$csrf_response" | jq -r '.headerName')
csrf_token=$(printf '%s' "$csrf_response" | jq -r '.token')
curl --fail --silent --show-error \
  --user "$APP_SECURITY_USER_USERNAME:$APP_SECURITY_USER_PASSWORD" \
  --cookie "$cookie_jar" \
  --header "$csrf_header: $csrf_token" \
  --header 'Content-Type: application/json' \
  --data '{"name":"Ada Lovelace","email":"ada@example.com"}' \
  http://localhost:8080/api/v1/customers
rm "$cookie_jar"
```

In Swagger UI, call `GET /csrf`, retain the browser session, copy the returned
token, then paste it into the optional `X-CSRF-TOKEN` header field on the POST
operation. The CSRF requirement remains enabled.

Example creation body:

```json
{
  "name": "Ada Lovelace",
  "email": "ada@example.com"
}
```

Names must be non-blank and no longer than 200 characters. Emails must be valid
and no longer than 254 characters. Creation returns the resource URI in
`Location`, which clients can use for the GET request.

Emails are trimmed and treated as case-insensitive for uniqueness. A duplicate
returns `409 Conflict`; invalid input returns `400`, and unknown IDs return `404`.
Errors use `application/problem+json`. Authenticated POST requests also require a
valid CSRF token under the existing security configuration.

The `verifyOpenApiCompatibility` check compares the active contract with
`src/test/resources/contracts/customer-api-v1-baseline.yaml` and runs as part of
`test` and `check`. Keep this baseline as the reviewed reference for v1;
introduce a new API version rather than making breaking changes to the released
v1 contract.

Customer records currently live in memory and are lost when the application
restarts. This is a sample API implementation, not production-ready persistence.
Use durable customer storage and production identity management before deployment.

## Run with Docker

Build the image from the repository root:

```sh
docker build -t simpleapp:local .
```

Provide the required credentials in the environment when starting the container;
they are not stored in the image:

```sh
export APP_SECURITY_USER_USERNAME='your-username'
export APP_SECURITY_USER_PASSWORD='your-password'
docker run --rm -p 8080:8080 \
  --env APP_SECURITY_USER_USERNAME \
  --env APP_SECURITY_USER_PASSWORD \
  simpleapp:local
```

The multi-stage build runs the Gradle checks and packages the generated OpenAPI
sources into the executable JAR. The runtime image uses Java 25 and runs as a
non-root user. As noted above, customer and user data are in-memory; durable
storage and production identity management are still required before deployment.

## Test

```sh
./gradlew test
```

Run the focused Cucumber acceptance scenarios separately:

```sh
./gradlew cucumberTest
```

`./gradlew check` runs both the existing test suite and the Cucumber acceptance
suite. The acceptance scenarios start the application on a random local port
with synthetic credentials and exercise the customer API over HTTP, including
the CSRF token and session-cookie flow.

Generate aggregate coverage for both `test` and `cucumberTest` with:

```sh
./gradlew --no-daemon clean codeCoverageReport
```

JaCoCo writes the HTML report to
`build/reports/jacoco/aggregate/html/index.html` and the XML report to
`build/reports/jacoco/aggregate/jacoco.xml`. Generated OpenAPI classes under
`rojatech.simpleapp.api.generated` are excluded from the handwritten production
coverage denominator; handwritten application and configuration code remains
included. The report shows line and branch coverage. No new coverage threshold
is enforced. CI uploads the HTML/XML reports as a downloadable workflow artifact.

## GitHub Actions CI and staging deployment

The `CI and staging deployment` workflow runs on pull requests to `main` and
pushes to `main`. It performs a clean Gradle check, verifies OpenAPI generation
and Cucumber report discovery, and builds the Docker image. A staging deployment
runs after a successful `main` push or a manual dispatch from `main`; the
protected GitHub `staging` Environment should require reviewer approval and
allow deployments only from `main`.

The workflow targets pre-provisioned AWS ECS Fargate and ECR resources. Configure
these variables in the GitHub `staging` Environment:

- `AWS_ACCOUNT_ID`, `AWS_REGION`, and `AWS_ROLE_ARN` for the deployment role
  trusted through GitHub OIDC.
- `ECR_REPOSITORY`, `ECS_CLUSTER`, `ECS_SERVICE`,
  `ECS_EXECUTION_ROLE_ARN`, and `ECS_LOG_GROUP`.
- `APP_CREDENTIALS_SECRET_ARN`, pointing to an AWS Secrets Manager JSON secret
  with `username` and `password` keys. Use dedicated staging credentials.
- `STAGING_BASE_URL`, the public HTTPS origin used by post-deployment checks.

The ECR repository must enforce immutable image tags. The ECS task execution
role must be allowed to read the credentials secret and write to the configured
CloudWatch log group. The GitHub OIDC role needs narrowly scoped ECR push, ECS
task registration/service update, `iam:PassRole` for the task execution role,
and Secrets Manager read access for the staging credentials. Scope the OIDC
trust policy to this repository's `staging` GitHub Environment subject, and
restrict that Environment to `main` with required reviewers. The workflow
deploys the image digest, not a mutable tag. It does not create AWS resources or
deploy to production.

At minimum, scope the GitHub role to `ecr:GetAuthorizationToken`,
`ecr:DescribeRepositories`, `ecr:ListImages`, `ecr:DescribeImages`, and
repository-scoped `ecr:BatchCheckLayerAvailability`,
`ecr:InitiateLayerUpload`, `ecr:UploadLayerPart`,
`ecr:CompleteLayerUpload`, and `ecr:PutImage`; `ecs:DescribeServices`,
`ecs:RegisterTaskDefinition`, and `ecs:UpdateService`;
`secretsmanager:GetSecretValue` for this single secret; and `iam:PassRole` only
for `ECS_EXECUTION_ROLE_ARN`. Scope actions to repository/service/task-role ARNs
where AWS supports resource-level permissions; `ecr:GetAuthorizationToken`
requires `Resource: "*"`.

The Secrets Manager value must be JSON with `username` and `password` string
fields. Configure the GitHub `staging` Environment with:

| Variable | Value |
| --- | --- |
| `AWS_ACCOUNT_ID` | AWS account that owns the ECR/ECS resources |
| `AWS_REGION` | AWS region for ECR, ECS, and Secrets Manager |
| `AWS_ROLE_ARN` | OIDC-assumable deployment role ARN |
| `ECR_REPOSITORY` | Existing immutable ECR repository name |
| `ECS_CLUSTER` | Existing ECS cluster name |
| `ECS_SERVICE` | Existing Fargate service name |
| `ECS_EXECUTION_ROLE_ARN` | Existing task execution role ARN |
| `ECS_LOG_GROUP` | Existing CloudWatch log group name |
| `APP_CREDENTIALS_SECRET_ARN` | Secrets Manager ARN for dedicated staging credentials |
| `STAGING_BASE_URL` | Reachable HTTPS origin of the staging service |

The task execution role needs permission to retrieve the configured secret (and
decrypt it if a customer-managed KMS key is used), pull the ECR image, and write
to the configured CloudWatch log group. The ECS service should route traffic to
the `simpleapp` container on port 8080. The GitHub deployment role also needs
read access to that secret for the remote integration check. Grant `iam:PassRole`
only for the configured ECS task execution role.

After ECS becomes stable, the workflow checks authenticated health, retrieves a
CSRF token, retains the session cookie, creates a uniquely named customer, and
retrieves it. The integration check requires the staging origin to be reachable
from the GitHub-hosted runner; use an appropriately secured self-hosted runner
if the service is private. The application currently stores customers and its
configured user in memory, so this staging setup is for demonstration and does
not make the application production-ready.

## Production note

The current user store is in-memory and contains one configured user. It is intended
for development or demonstration, not production account management: users are not
persistent and there is no account lifecycle or multi-user provisioning. Before
production deployment, use a persistent user store or an identity provider, and
serve authentication traffic over HTTPS.
