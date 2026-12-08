-- Topics and a small starter list of DevOps books; the admin adds the rest from the store

INSERT INTO topics (key, name, description, sort_order) VALUES
    ('Cloud', 'Cloud platforms', 'Run the app on AWS, Azure, GCP or DigitalOcean.', 1),
    ('VCS', 'Version control', 'Git and where your code lives.', 2),
    ('CI/CD', 'CI/CD and automation', 'From commit to live, automatically.', 3),
    ('Containers', 'Containers and orchestration', 'Package it. Orchestrate it. Route it.', 4),
    ('IaC', 'Infrastructure and configuration', 'Servers from files, not clicks.', 5),
    ('Monitoring', 'Monitoring, logging and tracing', 'Know before users do.', 6),
    ('Security', 'DevSecOps', 'Scan, secure and keep secrets safe.', 7),
    ('Build', 'Build and artifacts', 'Compile, package and store releases.', 8),
    ('Testing', 'Testing and planning', 'Plan the work and prove it works.', 9),
    ('Scripting', 'Linux and scripting', 'The foundation of every pipeline.', 10),
    ('Data', 'Databases and messaging', 'The data layer behind the app.', 11);

INSERT INTO books (id, title, subtitle, topic_key, logo_key, color1, color2, mrp_paise, price_paise, stock, pages, highlights) VALUES
    (1, 'AWS for DevOps', 'EKS, RDS and CloudWatch', 'Cloud', 'aws', '#37475A', '#0b1018', 109900, 79900, 14, 420, 'VPC, EKS and RDS wired correctly
Cost control from day one
IAM least-privilege patterns'),
    (2, 'Git Mastery', 'Branching, rebasing, recovery', 'VCS', 'git', '#F05032', '#5b1e13', 59900, 34900, 14, 474, 'Branching strategies for teams
Fix mistakes with reflog
Clean history with rebase'),
    (3, 'Jenkins CI/CD', 'Controller, Agents, Production', 'CI/CD', 'jenkins', '#D33833', '#4a0a08', 89900, 54900, 18, 360, 'Pipeline-as-code with a Jenkinsfile
Scale builds with agents
Automatic rollback when checks fail'),
    (4, 'Docker in Production', 'Ship small, safe images', 'Containers', 'docker', '#2496ED', '#0B3B66', 89900, 54900, 25, 380, 'Shrink images with multi-stage builds
Debug a crashing container
Harden images: non-root, scanned layers'),
    (5, 'Kubernetes Field Guide', 'Run it. Scale it. Fix it.', 'Containers', 'k8s', '#326CE5', '#12206b', 119900, 69900, 16, 480, 'Zero-downtime rolling deployments
Read pod events like a detective
Ingress and Services that scale'),
    (6, 'Terraform Infrastructure', 'Cloud as code, safely', 'IaC', 'tf', '#7B42BC', '#2a1250', 99900, 64900, 12, 410, 'Review every change with plan
Remote state with locking
Reusable modules across clouds'),
    (7, 'Ansible Automation', 'Configure servers at scale', 'IaC', 'ans', '#1A1A1A', '#7a0d0d', 79900, 49900, 7, 300, 'Idempotent playbooks
Roles and inventories
Agentless configuration over SSH'),
    (8, 'Prometheus Monitoring', 'Metrics and alerts that matter', 'Monitoring', 'prom', '#E6522C', '#4a1305', 79900, 49900, 10, 320, 'PromQL from basics to advanced
Alertmanager routing
Monitor Kubernetes and Spring Boot'),
    (9, 'SonarQube Code Quality', 'Quality gates for every PR', 'Security', 'sonar', '#4E9BCD', '#1e3b4e', 79900, 49900, 21, 306, 'Quality gates for every PR
Spot bugs and smells early
Security hotspots'),
    (10, 'Trivy Security Scanning', 'Images, repos and IaC', 'Security', 'trivy', '#1904DA', '#0a0253', 64900, 39900, 12, 332, 'Scan images, repos and IaC
Fail builds on critical CVEs
SBOM generation'),
    (11, 'Maven for Java Builds', 'Lifecycle and dependencies', 'Build', 'maven', '#C71A36', '#4c0a15', 74900, 44900, 3, 358, 'Lifecycle and dependencies
Multi-module projects
Reproducible builds'),
    (12, 'Linux for DevOps', 'Processes, files, systemd', 'Scripting', 'linux', '#3A3A3A', '#161616', 94900, 54900, 8, 410, 'Processes, files and permissions
systemd and journald
Troubleshoot a slow server');

-- Books added by the admin continue after the starter ids
SELECT setval('books_id_seq', (SELECT max(id) FROM books));
