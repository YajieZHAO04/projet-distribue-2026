# Car Rental Microservices (MLSD Project 2026)

Car rental application built with Java 21, Spring Boot, Gradle, Docker, and Kubernetes.

## Project Layout

- `car-rental-service/` — Fleet & rental REST API (port 8080), web UI, JPA persistence, and gRPC/REST client for billing.
- `billing-service/` — Pricing & booking service exposing REST (port 8081) and gRPC (port 9090), saving bookings to the database and text receipts to `/data/receipts`.
- `docker-compose.yml` & `nginx/default.conf` — Local stack with PostgreSQL 16, both services, and an Nginx reverse proxy on port 8088.
- `k8s/base/` — Namespace, ServiceAccounts, ConfigMap, Secret, PostgreSQL + PVC, receipts PVC, service Deployments/Services, and NGINX Ingress.
- `k8s/security/` — RBAC (`Role`/`RoleBinding`), `NetworkPolicy` rules, and a script to create a self-signed TLS secret.
- `k8s/istio/` — Istio `Gateway`, `VirtualService`, `DestinationRule`, `PeerAuthentication` (STRICT mTLS), and `AuthorizationPolicy`.
- `k8s/overlays/local/` & `k8s/overlays/cloud/` — Kustomize overlays for local clusters and cloud clusters (2 replicas, `LoadBalancer`, HPA).

## How Services Communicate

- `car-rental-service` calls `billing-service:9090` over **gRPC** for rental quotes (10% off for 7+ days), creating bookings on rent, and closing bookings on return.
- `car-rental-service` calls `billing-service:8081` over **REST** to check health and list bookings (and falls back to local calculation if `billing-service` is offline).
- Both services default to H2 in-memory storage when run directly, and switch to PostgreSQL when `SPRING_PROFILES_ACTIVE=postgres` is set.

## Build & Run Locally

Run tests and build JARs:

```powershell
cd car-rental-service
.\gradlew.bat clean test bootJar

cd ..\billing-service
.\gradlew.bat clean test bootJar
```

Start both services locally (two terminals):

```powershell
# Terminal 1
cd billing-service
java -jar build\libs\billing-service-0.0.1-SNAPSHOT.jar

# Terminal 2
cd car-rental-service
java -jar build\libs\car-rental-service-0.0.1-SNAPSHOT.jar
```

Open `http://localhost:8080/` in a browser.

## Run with Docker Compose

```powershell
docker compose up --build -d
```

- Gateway & UI: `http://localhost:8088/`
- Billing API via gateway: `http://localhost:8088/api/billing/bookings`

Stop the stack:

```powershell
docker compose down
```

## Build & Push Docker Images

```powershell
docker login
docker build -t yajiezhao04/projet-distribue-2026-service1:latest ./car-rental-service
docker build -t yajiezhao04/projet-distribue-2026-service2:latest ./billing-service
docker push yajiezhao04/projet-distribue-2026-service1:latest
docker push yajiezhao04/projet-distribue-2026-service2:latest
```

If you use a different username, update `images.newName` in `k8s/overlays/local/kustomization.yaml` and `k8s/overlays/cloud/kustomization.yaml`.

## Deploy on Kubernetes

Local cluster (Docker Desktop Kubernetes or Minikube):

```powershell
kubectl apply -k k8s/overlays/local
kubectl get all,pvc,ingress,networkpolicy -n car-rental
```

Optional self-signed TLS secret for HTTPS Ingress:

```powershell
.\k8s\security\generate-tls-secret.ps1
```

If no Ingress controller is installed, test via port forwarding:

```powershell
kubectl port-forward -n car-rental svc/car-rental-service 8080:8080
```

Optional Istio setup (requires Istio installed in the cluster):

```powershell
kubectl label namespace car-rental istio-injection=enabled --overwrite
kubectl apply -k k8s/istio
kubectl rollout restart deployment -n car-rental
```

Cloud cluster overlay:

```powershell
kubectl apply -k k8s/overlays/cloud
```

## Main Endpoints

`car-rental-service` (8080):
- `GET /` — Web UI
- `GET /health`, `GET /api/info`, `GET /actuator/health`
- `GET /cars` (`?available=true|false`, `?q=keyword`)
- `GET /cars/{plateNumber}`, `POST /cars`, `DELETE /cars/{plateNumber}`
- `PUT /cars/{plateNumber}?rent=true|false` (accepts `begin`/`end` or `startDate`/`endDate`)
- `GET /cars/{plateNumber}/quote?begin=...&end=...`
- `GET /cars/bookings`

`billing-service` (REST 8081 / gRPC 9090):
- `GET /health`, `GET /api/info`, `GET /actuator/health`
- `GET /bookings`, `GET /bookings/{id}`, `POST /bookings`
- `GET /bookings/quote?plateNumber=...&dailyPrice=...&begin=...&end=...`
- `PUT /bookings/{id}/close`, `PUT /bookings/car/{plateNumber}/close`
- `GET /bookings/receipts`
- gRPC `billing.BillingGrpc`: `CalculateQuote`, `CreateBooking`, `CloseBooking`
