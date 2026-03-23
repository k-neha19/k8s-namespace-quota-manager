# quota-manager

## Project Overview
`quota-manager` manages Kubernetes `ResourceQuota` objects **per namespace** and persists quota configuration in **MySQL**. It also provides a usage endpoint that counts how many pods are currently in the **`Running`** phase.

## Architecture Diagram (Explanation)
```
Browser (static UI)
   |
   |  POST /api/quotas
   |  GET  /api/usage/{namespace}
   v
QuotaController (REST)
   |
   v
QuotaService
   |---------------------> MySQL (ResourceQuotaConfigRepository)
   |
   |---------------------> KubernetesQuotaService (CoreV1Api)
                              - create/replace ResourceQuota
                              - list pods + count Running pods
```

## Tech Stack
- Java 17
- Spring Boot 3
- Spring Web + Thymeleaf (for server-side templates; UI is also available as static assets)
- Spring Validation (`jakarta.validation`)
- MySQL 8 + Spring Data JPA
- Official Kubernetes Java Client (`CoreV1Api`)
- Docker + Docker Compose
- Kubernetes YAML (Minikube deployment)

## API Endpoints
### Create quota
`POST /api/quotas`
- Creates a quota configuration for a namespace.
- If the quota already exists, returns `409 CONFLICT`.

Request body:
```json
{
  "namespace": "dev",
  "cpuLimit": "4",
  "memoryLimit": "8Gi",
  "podLimit": 10
}
```

### Update quota
`PUT /api/quotas/{namespace}`
- Updates an existing quota configuration.
- If the quota does not exist, returns `404 NOT_FOUND`.

Request body:
```json
{
  "cpuLimit": "2",
  "memoryLimit": "4Gi",
  "podLimit": 5
}
```

### Get quota details
`GET /api/quotas/{namespace}`

### Get usage (quota + running pods)
`GET /api/usage/{namespace}`

Response:
```json
{
  "namespace": "dev",
  "podsAllowed": 10,
  "podsRunning": 3,
  "cpuLimit": "4",
  "memoryLimit": "8Gi"
}
```

**Important:** `podsRunning` counts pods only when their phase is exactly **`Running`**.

## Kubernetes ResourceQuota Mapping
The application creates/replaces a fixed `ResourceQuota` name: `quota-manager` in the target namespace.

It sets these keys under `spec.hard`:
- `requests.cpu` = `cpuLimit`
- `requests.memory` = `memoryLimit`
- `count/pods` = `podLimit`

## UI (Simple Frontend)
- Static UI is available at: `http://localhost:8080/`
- It contains a form to enter namespace/CPU/memory/pod limit, submits via `fetch()` to the backend, and then loads usage to show the running pods count.

## Steps to Run Locally (Without Docker)
1. Prerequisites: Java 17, Maven, a reachable Kubernetes cluster.
2. Start MySQL.
3. Configure environment variables:
   - `DB_HOST` (default: `localhost`)
   - `DB_PORT` (default: `3306`)
   - `DB_NAME` (default: `quota_manager`)
   - `DB_USERNAME` (default: `root`)
   - `DB_PASSWORD` (required)
   - `KUBECONFIG` / `k8s.kubeconfigPath` (optional): if set, the app loads kubeconfig from that path; otherwise it falls back to in-cluster/default behavior.

Run:
```bash
mvn clean package
java -jar target/quota-manager-0.0.1-SNAPSHOT.jar
```

## Steps to Run with Docker (Compose)
1. Start services:
```bash
docker compose up --build
```
2. Open:
   - UI: `http://localhost:8080/`

Notes:
- The UI triggers Kubernetes operations when you submit the quota form.
- Kubernetes access depends on your environment (kubeconfig file or in-cluster config).

## Docker Build
```bash
docker build -t quota-manager:latest .
docker run -p 8080:8080 --env DB_HOST=... --env DB_PASSWORD=... quota-manager:latest
```

## Steps to Deploy in Minikube
1. Ensure Minikube is running:
```bash
minikube start
```
2. Build and load the Docker image into Minikube:
```bash
eval $(minikube docker-env)
docker build -t quota-manager:latest .
```
3. Apply Kubernetes manifests (in this order):
```bash
kubectl apply -f k8s/namespace.yaml
kubectl apply -f k8s/mysql.yaml
kubectl apply -f k8s/rbac.yaml
kubectl apply -f k8s/deployment.yaml
```
Notes:
- This also creates a `dev` namespace (because the UI uses `dev` by default).
- If you change the UI namespace input to something else, you must create that namespace too.
4. Access the app:
```bash
kubectl get svc -n quota-manager quota-manager
```
Then open:
`http://<minikube-ip>:<nodePort>/`

## Suggested API Test Cases
1. `POST /api/quotas` with valid payload creates DB record and attempts ResourceQuota upsert.
2. `POST /api/quotas` for the same namespace returns `409 CONFLICT`.
3. `PUT /api/quotas/{namespace}` for a non-existent namespace returns `404 NOT_FOUND`.
4. `GET /api/quotas/{namespace}` returns stored quota JSON.
5. `GET /api/usage/{namespace}` returns `podsRunning` counting only pods in `Running` phase.
6. Validation:
   - Missing/blank `cpuLimit` or `memoryLimit` returns `400 VALIDATION_FAILED`.
   - Blank/empty namespace returns `400 BAD_REQUEST`.

## Future Improvements
- Add authentication/authorization (JWT or OAuth) for admin endpoints.
- Support fine-grained ResourceQuota settings beyond CPU/memory/pod count.
- Add integration tests with a test Kubernetes cluster (or mocked CoreV1Api).
- Provide async Kubernetes syncing + retry/backoff for transient API failures.

