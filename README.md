## Local Development

Requirements:

- Java 21
- Docker
- PostgreSQL through Docker Compose
- RSA signing and verification keys

Start PostgreSQL:

```bash
docker compose up -d
```

Load environment variables and start the application:

```bash
set -a
source ./.env
set +a

./mvnw spring-boot:run
```

Swagger UI:

http://localhost:8081/swagger-ui.html

Run automated tests:

```bash
./mvnw clean verify
```

Centralized configuration and other infrastructure
are deployed and tested in Azure Kubernetes Service.


## Azure Kubernetes Deployment

User Service is deployed to Azure Kubernetes Service
using Helm.

### Prerequisites

- Azure Kubernetes cluster
- Azure Container Registry
- Azure Database for PostgreSQL
- kubectl
- Helm
- Existing Kubernetes Secrets:
  - user-service-db
  - user-service-jwt

### Development deployment

```bash
helm upgrade --install user-service ./helm \
  --namespace eventflow \
  -f ./helm/values-dev.yaml \
  --wait \
  --timeout 5m
```

### Access the API

```bash
kubectl port-forward \
  -n eventflow \
  service/user-service \
  8081:8081
```

Swagger UI: http://localhost:8081/swagger-ui.html

### Environments

The Helm chart supports separate development and
production configuration files.

Production requires a separate namespace, database,
database credentials and RSA signing keys.

Credentials and private keys are managed outside
the Helm chart using Kubernetes Secrets.

## Shared configuration

Inject UserSettings, which extends the starter's ServiceSettings. Use
`getProperty(key, type)` for static settings and secrets. Spring Environment
resolves placeholders and applies its standard property source precedence.
Use `getDynamic(REGISTRATION_ENABLED)` for the declared dynamic value.
The two lookups stay independent even when their keys match.
JWT keys remain mounted files. JWT issuance and validation use app.jwt settings.
The database password stays in Spring configuration. Boot retains ownership
of DataSource initialization. Never return settings through a controller.

Declare dynamic keys and bounds in UserSettings.dynamicSchema() using typed
descriptors. Put local defaults and environment aliases in application.yaml.
At startup, only declared keys seed the validated dynamic snapshot. Disabling
etcd keeps that snapshot local. Removing a remote key restores its captured
default. Neither getter falls back to the other source. Read isRegistrationEnabled() for each registration attempt.
A bad update preserves the entire previous snapshot. Coordinate changes to the
allowlist with the infrastructure sync schema and both environments.

Before publication, install the reviewed starter locally with
`(cd ../eventflow-common && bash mvnw -B clean install)`.
For focused settings tests run `bash mvnw -B -Dtest=UserSettingsTest test`.
See the starter README for release publication and package permissions.

Use Java 21 and `com.eventflow:configuration-spring-boot-starter:0.1.0`.
The GitHub Packages registry is `https://maven.pkg.github.com/rsoskupina11/eventflow-common`.
Grant this repository read access to both the common parent and configuration package.
This service does not depend on the resilience starter.
Before local builds supply PACKAGES_USER and PACKAGES_TOKEN (classic PAT with
read:packages) through your secret manager. Use the Maven settings below or merge
its github server into your private Maven settings for the other commands in this README.

```bash
./mvnw -s .mvn/github.xml clean verify
docker build --secret id=PACKAGES_USER,env=PACKAGES_USER \
  --secret id=PACKAGES_TOKEN,env=PACKAGES_TOKEN -t user-service:local .
```

Local and test runs use application.yaml defaults unless eventflow.etcd.enabled
is explicitly enabled. UserSettings reads app.registration.enabled (default true). Only true and false are accepted from etcd.
The Helm deployment uses the user-etcd Secret (username, password and ca.crt)
and reads only /eventflow/dev/user/ or /eventflow/prod/user/. Initial connection
is required in AKS. Later failures keep the last valid snapshot in memory.

Follow the eventflow-infrastructure README before deploying. Seed both environments
first. Change config/dev/user-service.yaml there and push to main for live development
updates. Production sync and image promotion each require a separate main dispatch
with confirm_production=true. Check pod UIDs and restart counts before and after.