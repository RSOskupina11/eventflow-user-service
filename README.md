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