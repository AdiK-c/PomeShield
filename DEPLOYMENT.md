# PomeShield Production Deployment & Architecture Guide

## 1. Overview
PomeShield is packaged as a multi-container Docker deployment consisting of four services:
1. `pomeshield-frontend`: React/Vite SPA hosted on Nginx 1.25 Alpine reverse proxy.
2. `pomeshield-backend`: Spring Boot 3.3.5 / Java 21 container with graceful shutdown and health probes.
3. `pomeshield-ai-service`: Python 3.11 / FastAPI microservice executing dual-model inference (XGBoost + Ridge) on MobileNetV2 features.
4. `pomeshield-postgres`: PostgreSQL 16 Alpine container with persistent named volumes.

---

## 2. Supported Production TLS Deployment Modes

PomeShield explicitly supports two production deployment architectures:

### Mode A: External TLS Termination (Recommended for Cloud Ingress)
**Architecture:**
- An external ingress controller, Application Load Balancer (AWS ALB), Cloudflare, or Traefik terminates TLS on public port 443.
- The external ingress forwards traffic over private network to Nginx on port 80 with standard forwarded headers:
  - `X-Forwarded-Proto: https`
  - `X-Forwarded-For: <client_ip>`
  - `X-Forwarded-Host: <domain>`
- Nginx preserves the forwarded headers via internal `map` directives and passes them to Spring Boot.
- Spring Boot operates with `server.forward-headers-strategy: framework` to reflect HTTPS in context, security filters, and HSTS headers.
- **Port Exposure:** Only port 80 is published to the load balancer target group. **Port 443 is NOT published on the host.**
- **Internal Network:** PostgreSQL (5432), Backend (8080), and AI Service (8000) are sealed inside the internal Docker bridge network (`project_pomeshield-network`) with zero public host bindings.

**Execution Command:**
```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d
```

#### Configuring Trusted Proxy CIDRs (Mode A)
In Mode A, Nginx only trusts `X-Forwarded-Proto` and `X-Forwarded-For` from explicitly defined upstream proxies to prevent header spoofing from untrusted clients.

Operators **must supply their exact ingress CIDRs** in `frontend/nginx.conf`:
```nginx
geo $realip_remote_addr $is_trusted_proxy {
    default 0;
    127.0.0.1/32 1;
    ::1/128 1;
    # Add your infrastructure CIDRs here:
    <INGRESS_SUBNET_CIDR> 1;
}

set_real_ip_from 127.0.0.1/32;
set_real_ip_from ::1/128;
set_real_ip_from <INGRESS_SUBNET_CIDR>;
```

**Provider-Specific Instructions:**
- **AWS Application Load Balancer (ALB):** Specify the private VPC subnet CIDRs where ALB Elastic Network Interfaces (ENIs) are provisioned (e.g., `10.0.1.0/24`, `10.0.2.0/24`). Do not trust the entire VPC.
- **Cloudflare Ingress / CDN:** Obtain current, authoritative IP ranges directly from Cloudflare's published API: `https://www.cloudflare.com/ips/`. Add each official CIDR block to the trusted proxy list.
- **Kubernetes / Traefik / NGINX Ingress Controller:** Specify the pod CIDR or internal service cluster IP range allocated to the ingress controller.

> [!WARNING]
> Never use `0.0.0.0/0` or broad unrestricted defaults (such as full `/8` or `/12` RFC1918 supernets) in production. Doing so permits untrusted clients to spoof client IP addresses and protocol headers.

---

### Mode B: Direct Nginx TLS Termination
**Architecture:**
- Nginx directly terminates TLS 1.2 and TLS 1.3 on port 443 using externally supplied, authorized certificates.
- Port 80 redirects all HTTP traffic to HTTPS (`301 Moved Permanently`), while preserving the `/healthz` liveness probe.
- High-grade TLS ciphers, session caching, and HTTP Strict Transport Security (`Strict-Transport-Security: max-age=63072000; includeSubDomains; preload`) are enforced.
- Certificates are mounted read-only (`:ro`) into the container at `/etc/nginx/certs/live/fullchain.pem` and `/etc/nginx/certs/live/privkey.pem`.
- **Port Exposure:** Both port 80 (HTTP redirect) and port 443 (HTTPS TLS listener) are published.
- **Internal Network:** Internal services remain sealed.

**Prerequisites:**
Place authorized certificate and private key on host:
```text
certs/fullchain.pem
certs/privkey.pem
```

**Execution Command:**
```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml -f docker-compose.prod.tls.yml up -d
```

---

## 3. Persistent Data & Storage Management

All stateful data is isolated in Docker named volumes:
- `project_postgres_data`: Mounted to `/var/lib/postgresql/data`. Database records survive container destruction and restarts.
- `project_storage_data`: Mounted to `/app/storage`. User uploads (`/app/storage/uploads`), heatmaps, and generated PDF reports are persisted outside container layers with ownership by unprivileged user `appuser:appgroup`.
- `project_backend_logs`: Mounted to `/app/logs` for persistent application diagnostic history.

---

## 4. Operational Runbook

### Health Probes
| Service | Endpoint | Probe Method | Expected Response |
|---|---|---|---|
| Frontend | `http://<host>/healthz` | HTTP GET | `HTTP 200 OK` (`healthy`) |
| Backend | `http://<host>/actuator/health` | HTTP GET | `HTTP 200 OK` (`{"status":"UP"}`) |
| AI Service | `http://ai-service:8000/health` | Internal HTTP GET | `HTTP 200 OK` (`{"status":"HEALTHY", ...}`) |
| PostgreSQL | `pg_isready` | CLI Probe | `accepting connections` |

### Backup & Restore Guardrails
- **Backup:** Execute `scripts/backup-db.ps1` to generate a compressed custom-format archive.
- **Restore:** `scripts/restore-db.ps1` strictly prohibits restoring directly into `pomegranate_db` by default. Testing restores requires an explicitly named isolated test database (e.g. `-TargetDb "test_restore_verify" -CreateDatabaseIfNotExists`).
