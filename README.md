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
helm upgrade --install user-service ./helm/user-service \
  --namespace eventflow \
  -f ./helm/user-service/values-dev.yaml \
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