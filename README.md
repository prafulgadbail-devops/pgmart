<p align="center">
  <img src="docs/pgmart-logo.svg" alt="PGMart" width="360">
</p>

<p align="center">
  A microservices book store for cloud and DevOps books, on Amazon EKS.<br>
  Customers order and pay; the admin adds books with real cover images and runs orders and stock.
</p>

<p align="center">
  <a href="https://pgmart.aws.prafulgadbail.online"><b>Live demo</b></a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#deployment-proof">Deployment proof</a> ·
  <a href="#kubernetes">Kubernetes</a>
</p>

<p align="center">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-orange">
  <img alt="Spring Boot" src="https://img.shields.io/badge/Spring%20Boot-microservices-6DB33F">
  <img alt="React" src="https://img.shields.io/badge/React-TypeScript-61DAFB">
  <img alt="PostgreSQL" src="https://img.shields.io/badge/PostgreSQL-RDS-336791">
  <img alt="Amazon EKS" src="https://img.shields.io/badge/Amazon-EKS-FF9900">
  <img alt="Amazon S3" src="https://img.shields.io/badge/Amazon-S3-569A31">
  <img alt="Amazon CloudFront" src="https://img.shields.io/badge/Amazon-CloudFront-8C4FFF">
  <img alt="Docker" src="https://img.shields.io/badge/Docker-containers-2496ED">
  <img alt="Jenkins" src="https://img.shields.io/badge/Jenkins-CI%2FCD-D24939">
  <img alt="DevSecOps" src="https://img.shields.io/badge/DevSecOps-SonarQube%20%C2%B7%20Trivy%20%C2%B7%20Gitleaks-1F2937">
</p>

<p align="center">
  <a href="https://github.com/prafulgadbail-devops/terraform-aws-infra/tree/main/projects/pgmart"><img src="docs/terraform-banner.svg" alt="Terraform code for this infrastructure" width="800"></a>
</p>

## Architecture

![PGMart on AWS](docs/architecture.svg)

**How a request flows**

1. The browser opens `pgmart.aws.prafulgadbail.online`. Route 53 points the name to CloudFront, and an ACM certificate (issued in `us-east-1`) secures it.
2. CloudFront has two origins. The default behaviour (`/*`) serves the React build from the **S3 frontend bucket**. The `/api/*` behaviour goes to the **public ALB**.
3. The **public ALB** sits in public subnets, and its security group accepts traffic only from CloudFront. It forwards to **gateway-service** on Amazon EKS (private subnets). The gateway is the single entry point: it routes to the services, rate-limits, and blocks `/internal`.
4. Each service has its own database (`userdb`, `catalogdb`, `orderdb`) on **RDS PostgreSQL**.
5. **user-service** and **order-service** send mail through Amazon SES. **order-service** talks to Razorpay for payments and refunds.
6. Admin cover uploads go straight to the **S3 media bucket** with a signed URL. **catalog-service** signs the URL using EKS Pod Identity, and CloudFront serves the images from `/covers/*`.

## CI/CD

![PGMart CI/CD](docs/cicd.svg)

## Services

| Service | What it does |
|---|---|
| `gateway-service` | Single entry for `/api/*`: routes to the services, rate limit, blocks `/internal` |
| `user-service` | Sign-up with email code, login (JWT), profile and addresses |
| `catalog-service` | Books, topics, stock, wishlist; admin adds books and uploads covers to S3 |
| `order-service` | Orders, Razorpay payments, order emails, admin order desk |
| `frontend` | React + Vite store (opens at `/`) and the admin console (`/admin`) |

## DevOps highlights

- **Containers:** every service and the frontend has its own `Dockerfile`.
- **CI:** each service and the frontend has its own `Jenkinsfile`, with SonarQube, Trivy and Gitleaks checks.
- **Kubernetes:** namespace, ConfigMap and Secret kept apart, deployments, services, a Horizontal Pod Autoscaler and an ALB ingress.
- **Health checks:** the services expose liveness and readiness health groups.
- **Database migrations:** versioned with Flyway and applied when a service starts, one database per service.
- **Static frontend:** the React build is served from S3 behind CloudFront, on the same domain as the API.
- **Keyless AWS access:** EKS Pod Identity instead of stored access keys.
- **Tests:** unit tests in all four services and in the frontend.

## Tech stack

| Layer | Tools |
|---|---|
| Backend | Java 21, Spring Boot, Flyway migrations |
| Frontend | React, TypeScript, Vite |
| Database | PostgreSQL on Amazon RDS |
| Containers and compute | Docker, Amazon EKS, Horizontal Pod Autoscaler |
| Edge and storage | Route 53, ACM, CloudFront, S3 |
| Integrations | Razorpay (payments), Amazon SES (email) |
| Quality and security | Jenkins, SonarQube, Trivy, Gitleaks |

## Security

- Only CloudFront and the ALB face the internet. The EKS pods and the database run in private subnets.
- The ALB security group allows inbound traffic only from CloudFront (the AWS managed prefix list), so the ALB address cannot be used directly.
- `gateway-service` rate-limits requests and blocks `/internal` routes.
- RDS is not publicly accessible. Its security group allows port 5432 only from the EKS security group.
- `catalog-service` signs upload URLs with EKS Pod Identity, so the pods hold no static AWS keys.
- HTTPS everywhere, with ACM certificates on CloudFront and the ALB.
- Real secrets are not in Git. `k8s/secret.yaml` is git-ignored and `k8s/secret.example.yaml` is the template.

## Deployment proof

<p align="center">
  <img src="docs/proof-banner.svg" alt="Click any section below to open the screenshots" width="800">
</p>

Screenshots from the live deployment at **pgmart.aws.prafulgadbail.online**. Click a section to open it.

<details>
<summary><b>🌐 1 · Live application</b> &nbsp;·&nbsp; the store running on the custom domain</summary>

<br>

#### 1.1 · Home page

`Route 53` `CloudFront` `S3`

> The store loads on the custom domain, served from CloudFront.

<p align="center">
  <img src="docs/screenshots/01-app/01-home.png" alt="PGMart home page" width="800">
</p>

---

#### 1.2 · Order placed (Cash on Delivery)

`Frontend` `Gateway` `user-service` `order-service`

> A logged-in customer places order `PGM-100001` through the whole stack.

<p align="center">
  <img src="docs/screenshots/01-app/02-main-feature.png" alt="Order placed" width="800">
</p>

---

#### 1.3 · API calls return 200

`CloudFront` `/api/*` `200 OK`

> The browser calls `/api/*` on the same domain and gets `200 OK` from the backend.

<p align="center">
  <img src="docs/screenshots/01-app/03-network-api-200.png" alt="API calls in the Network tab" width="800">
</p>

</details>

<details>
<summary><b>☁️ 2 · Frontend delivery</b> &nbsp;·&nbsp; Route 53 → CloudFront → S3</summary>

<br>

#### 2.1 · S3 bucket for the frontend

`S3`

> The `pgmart-frontend` bucket holding the React build (the static frontend).

<p align="center">
  <img src="docs/screenshots/02-frontend/01-s3-bucket-objects.png" alt="S3 bucket objects" width="800">
</p>

---

#### 2.2 · CloudFront distribution and custom domain

`CloudFront` `ACM` `Route 53`

> The distribution that serves the custom domain `pgmart.aws.prafulgadbail.online`.

<p align="center">
  <img src="docs/screenshots/02-frontend/02-cloudfront-general.png" alt="CloudFront general" width="800">
</p>

---

#### 2.3 · CloudFront origins: S3 and ALB

`S3 origin` `ALB origin`

> Two origins: the S3 frontend bucket and the public ALB for the API.

<p align="center">
  <img src="docs/screenshots/02-frontend/03-cloudfront-origins.png" alt="CloudFront origins" width="800">
</p>

---

#### 2.4 · CloudFront behaviours: `/api/*` and default

`/*  →  S3` `/api/*  →  ALB`

> The default behaviour serves the frontend; `/api/*` goes to the backend.

<p align="center">
  <img src="docs/screenshots/02-frontend/04-cloudfront-behaviors.png" alt="CloudFront behaviors" width="800">
</p>

</details>

<details>
<summary><b>☸️ 3 · Backend on EKS</b> &nbsp;·&nbsp; namespace <code>pgmart</code></summary>

<br>

#### 3.1 · Worker nodes, pods, deployments and services

`EKS` `pgmart namespace`

> The worker nodes and all the workloads running in the `pgmart` namespace.

<p align="center">
  <img src="docs/screenshots/03-backend/01-k8s-workloads.png" alt="Nodes, pods, deployments and services" width="800">
</p>

---

#### 3.2 · Ingress and cluster add-ons

`Ingress` `kube-system`

> The ingress that creates the ALB, plus the system pods (load balancer controller, metrics server, Pod Identity).

<p align="center">
  <img src="docs/screenshots/03-backend/02-k8s-ingress-system.png" alt="Ingress and kube-system pods" width="800">
</p>

---

#### 3.3 · Service startup and health

`user-service` `RDS` `Flyway`

> `user-service` connects to RDS, Flyway checks the schema, and Tomcat starts. The health endpoint answers `UP`.

<p align="center">
  <img src="docs/screenshots/03-backend/03-k8s-pod-logs.png" alt="user-service startup logs" width="800">
</p>

Health endpoint (`/actuator/health`, checked from inside the pod):

```json
{"groups":["liveness","readiness"],"status":"UP"}
```

</details>

<details>
<summary><b>🗄️ 4 · Database on RDS</b> &nbsp;·&nbsp; Amazon RDS PostgreSQL</summary>

<br>

#### 4.1 · RDS instance `pgmart-db`

`RDS` `PostgreSQL`

> The database instance behind all three services.

<p align="center">
  <img src="docs/screenshots/04-database/01-rds-summary.png" alt="RDS summary" width="800">
</p>

---

#### 4.2 · Private connectivity

`Private` `Not publicly accessible`

> The database is not reachable from the internet.

<p align="center">
  <img src="docs/screenshots/04-database/02-rds-connectivity.png" alt="RDS connectivity" width="800">
</p>

---

#### 4.3 · Security group: port 5432 from EKS only

`Port 5432` `EKS only`

> Port 5432 is open only to the EKS security group.

<p align="center">
  <img src="docs/screenshots/04-database/03-rds-sg-inbound.png" alt="RDS security group inbound rules" width="800">
</p>

---

#### 4.4 · Order saved in the database

`orderdb`

> The order from step 1.2 stored in `orderdb`.

<p align="center">
  <img src="docs/screenshots/04-database/04-db-users-orders.png" alt="Users and orders in the databases" width="800">
</p>

</details>

## Kubernetes

Manifests live in [`k8s/`](k8s):

| File | Purpose |
|---|---|
| `namespace.yaml` | The `pgmart` namespace |
| `configmap.yaml` | Non-secret settings for the services |
| `secret.example.yaml` | Template for the secret. Copy it to `secret.yaml` and fill in real values. `secret.yaml` is git-ignored |
| `deployment.yaml` | The four backend deployments |
| `service.yaml` | ClusterIP services (port 80 to container port 8080) |
| `hpa.yaml` | Horizontal Pod Autoscaler |
| `ingress.yaml` | ALB ingress for `/api/*` |

## Repository layout

```
.
├── services/
│   ├── gateway-service/     # routing, rate limit
│   ├── user-service/        # sign-up, login, profile
│   ├── catalog-service/     # books, stock, cover uploads
│   └── order-service/       # orders, payments, emails
├── frontend/                # React + Vite store and admin console
├── k8s/                     # Kubernetes manifests (secret.example.yaml is the template)
├── docs/
│   ├── architecture.svg
│   ├── cicd.svg
│   ├── pgmart-logo.svg
│   └── screenshots/         # deployment proof, one folder per layer
└── docker-compose.yml
```

---

Designed and built by [Praful Gadbail](https://github.com/prafulgadbail-devops).