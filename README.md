<p align="center">
  <img src="docs/pgmart-logo.svg" alt="PGMart" width="360">
</p>

<p align="center">
  A microservices book store for cloud and DevOps books, on Amazon EKS.<br>
  Customers order and pay; the admin adds books with real cover images and runs orders and stock.
</p>

<p align="center">
  <a href="#architecture">Architecture</a> ·
  <a href="#platform-on-eks">Platform</a> ·
  <a href="#security">Security</a> ·
  <a href="#deployment-proof">Deployment proof</a>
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
  <img alt="Terraform" src="https://img.shields.io/badge/Terraform-IaC-7B42BC?logo=terraform&logoColor=white">
  <img alt="AWS Secrets Manager" src="https://img.shields.io/badge/AWS-Secrets%20Manager-DD344C">
  <img alt="Helm" src="https://img.shields.io/badge/Helm-add--ons-0F1689?logo=helm&logoColor=white">
  <img alt="Prometheus" src="https://img.shields.io/badge/Prometheus-metrics-E6522C?logo=prometheus&logoColor=white">
  <img alt="Grafana" src="https://img.shields.io/badge/Grafana-dashboards-F46800?logo=grafana&logoColor=white">
  <img alt="Loki" src="https://img.shields.io/badge/Loki-logs-F5A800?logo=grafana&logoColor=white">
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
3. The **public ALB** sits in public subnets, and its security group accepts traffic only from CloudFront. It forwards to **gateway-service** on Amazon EKS. The gateway is the single entry point: it routes to the services, rate-limits, and blocks `/internal`.
4. Each service has its own database (`userdb`, `catalogdb`, `orderdb`) on **RDS PostgreSQL**.
5. **user-service** and **order-service** send mail through Amazon SES. **order-service** talks to Razorpay for payments and refunds.
6. Admin cover uploads go straight to the **S3 media bucket** with a signed URL. **catalog-service** signs the URL using EKS Pod Identity, and CloudFront serves the images from `/covers/*`.
7. Passwords and keys live in **AWS Secrets Manager**. **External Secrets Operator** copies them into Kubernetes Secrets, and **Reloader** restarts the pods when they change.

## CI/CD

![PGMart CI/CD](docs/cicd.svg)

## Platform on EKS

Add-ons are installed with Helm by the scripts in [`eks-addons/`](eks-addons), with pinned chart versions.

| Add-on | What it does here | Chart |
|---|---|---|
| **AWS Load Balancer Controller** | Creates the ALB from the Ingress | 3.7.1 |
| **External Secrets Operator** | Syncs AWS Secrets Manager into Kubernetes Secrets | 2.15.0 |
| **Reloader** | Restarts pods when a ConfigMap or Secret changes | 2.2.20 |
| **Cluster Autoscaler** | Adds and removes worker nodes | 9.61.0 |
| **Metrics Server** | CPU and memory metrics for the Horizontal Pod Autoscaler | 3.14.0 |
| **EBS CSI Driver** | Encrypted `gp3` volumes | 2.70.0 |
| **kube-prometheus-stack** | Prometheus metrics and Grafana dashboards | 96.2.1 |
| **Loki** | Log storage in Amazon S3 | 7.7.0 |
| **Alloy** | Collects pod logs and sends them to Loki | 1.16.1 |

<details>
<summary><b>🔑 IAM roles and EKS Pod Identity</b> &nbsp;·&nbsp; one role per service account, no access keys in pods</summary>

<br>

| Service account | IAM role | Permission |
|---|---|---|
| `catalog-service` | `pgmart-eks-catalog-role` | `s3:PutObject` on the media bucket |
| `external-secrets` | `pgmart-eks-eso-role` | Read `pgmart/*` secrets and the RDS master secret |
| `loki` | `pgmart-eks-loki-role` | List, read, write and delete in the logs bucket |
| `aws-load-balancer-controller` | `shared-eks-alb-controller-role` | AWS Load Balancer Controller policy |
| `ebs-csi-controller-sa` | `shared-eks-ebs-csi-role` | `AmazonEBSCSIDriverPolicy` |
| `cluster-autoscaler` | `shared-eks-cluster-autoscaler-role` | Describe and scale the node group |

Roles and Pod Identity associations are created with [Terraform](https://github.com/prafulgadbail-devops/terraform-aws-infra/tree/main/projects).

</details>

## Services

| Service | What it does |
|---|---|
| `gateway-service` | Single entry for `/api/*`: routes to the services, rate limit, blocks `/internal` |
| `user-service` | Sign-up with email code, login (JWT), profile and addresses |
| `catalog-service` | Books, topics, stock, wishlist; admin adds books and uploads covers to S3 |
| `order-service` | Orders, Razorpay payments, order emails, admin order desk |
| `frontend` | React + Vite store (opens at `/`) and the admin console (`/admin`) |

## DevOps highlights

- **Infrastructure as code:** EKS, RDS, ECR, S3, IAM, CloudFront and Route 53 with Terraform, remote state in S3.
- **CI/CD:** a `Jenkinsfile` per service and for the frontend: Gitleaks, build and test, Trivy, SonarQube quality gate, deploy, Slack notification.
- **Images:** one immutable ECR tag per build, scanned by Trivy before the push.
- **Zero-downtime rollouts:** rolling updates with `maxUnavailable: 0`, plus startup, liveness and readiness probes.
- **Scaling:** Horizontal Pod Autoscaler for pods, Cluster Autoscaler for nodes.
- **Configuration and secrets:** ConfigMaps for settings, AWS Secrets Manager for secrets, Reloader to pick up changes.
- **Observability:** metrics in Prometheus and Grafana, logs through Alloy into Loki.
- **Database migrations:** versioned with Flyway, one database per service.
- **Tests:** unit tests in all four services and in the frontend.

## Tech stack

| Layer | Tools |
|---|---|
| Backend | Java 21, Spring Boot, Flyway migrations |
| Frontend | React, TypeScript, Vite |
| Database | PostgreSQL on Amazon RDS |
| Infrastructure | Terraform, Helm |
| Containers and compute | Docker, Amazon EKS, Horizontal Pod Autoscaler |
| Edge and storage | Route 53, ACM, CloudFront, S3 |
| Integrations | Razorpay (payments), Amazon SES (email) |
| Secrets and identity | AWS Secrets Manager, External Secrets Operator, IAM, EKS Pod Identity |
| Observability | Prometheus, Grafana, Loki, Alloy |
| Quality and security | Jenkins, SonarQube, Trivy, Gitleaks |

## Security

| Area | What is in place |
|---|---|
| **Edge** | HTTPS with ACM certificates on CloudFront and the ALB |
| **ALB** | Security group accepts traffic only from the CloudFront prefix list |
| **Cluster** | Private EKS API endpoint, deployments run from the Jenkins server; IMDSv2 required on nodes |
| **Database** | RDS in private subnets, port 5432 open only to the EKS nodes and the Jenkins server |
| **AWS access** | EKS Pod Identity, one IAM role per service account |
| **Secrets** | AWS Secrets Manager with External Secrets Operator, no secret values in Git |
| **Application** | `gateway-service` rate-limits requests and blocks `/internal` routes |
| **Pipeline** | Gitleaks, Trivy and the SonarQube quality gate stop a bad build |
| **Storage** | S3 buckets are private; CloudFront reads through Origin Access Control |

## Deployment proof

<p align="center">
  <img src="docs/proof-banner.svg" alt="Click any section below to open the screenshots" width="800">
</p>

Screenshots from the deployment on AWS. Click a section to open it.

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
| `secret-store.yaml` | Connects External Secrets Operator to AWS Secrets Manager |
| `externalsecret.yaml` | Which keys each service gets |
| `serviceaccount.yaml` | Service account for `catalog-service` (Pod Identity) |
| `deployments/` | One deployment per service, so each pipeline updates only its own |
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
├── k8s/                     # Kubernetes manifests
├── eks-addons/              # Helm install scripts for cluster add-ons
├── docs/
│   ├── architecture.svg
│   ├── cicd.svg
│   ├── pgmart-logo.svg
│   └── screenshots/         # deployment proof, one folder per layer
└── docker-compose.yml
```

---

<p align="center">
  <a href="https://github.com/prafulgadbail-devops"><img src="docs/footer-banner.svg" alt="Designed and built by Praful Gadbail, DevOps Engineer" width="100%"></a>
</p>