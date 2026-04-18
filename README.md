# DataSync — Real-Time CDC Pipeline

A production-ready Change Data Capture (CDC) pipeline that syncs a PostgreSQL e-commerce database to Elasticsearch in real time using Debezium, Apache Kafka, and Spring Boot.

## Architecture

```
PostgreSQL (WAL)
     │
     ▼
Debezium Connector (Kafka Connect)
     │  db.public.products
     ▼
Apache Kafka
     │
     ▼
Transformation Service (Spring Boot)
  ├── Idempotency check (Redis)
  ├── Category enrichment (PostgreSQL → Redis cache)
  ├── Publish to products.enriched
  └── Write to Elasticsearch
     │
     ▼
Elasticsearch 8.x
     │
     ▼
Kibana / Grafana dashboards
```

## Tech Stack

| Layer | Technology |
|---|---|
| Database | PostgreSQL 15 (WAL logical replication) |
| CDC | Debezium 2.x PostgreSQL Connector |
| Message Broker | Apache Kafka 3.x + Kafka Connect |
| Transformation | Spring Boot 3.x (Java 17) |
| Cache | Redis 7 |
| Search Index | Elasticsearch 8.x |
| Monitoring | Prometheus + Grafana |
| Observability | Kibana |

## Services

| Service | Port | URL |
|---|---|---|
| Kafka UI | 8090 | http://localhost:8090 |
| Kibana | 5601 | http://localhost:5601 |
| Grafana | 3000 | http://localhost:3000 |
| Pipeline Health API | 8082 | http://localhost:8082/api/v1/sync/health |
| Transformation Actuator | 8080 | http://localhost:8080/actuator/health |
| Elasticsearch | 9200 | http://localhost:9200 |

Grafana default credentials: `admin / admin`

## Prerequisites

- Docker Desktop (with at least 4 GB RAM allocated)
- Git

## Quick Start

### 1. Clone the repository

```bash
git clone https://github.com/CheapeN1/Datasync.git
cd Datasync
```

### 2. Start all infrastructure

```bash
docker-compose up -d
```

Wait ~60 seconds for all services to become healthy. You can monitor with:

```bash
docker-compose ps
```

### 3. Deploy the Debezium connector

```bash
bash scripts/deploy-connectors.sh
```

### 4. Verify the pipeline

```bash
# Check pipeline health
curl http://localhost:8082/api/v1/sync/health

# Check products in Elasticsearch
curl http://localhost:9200/products/_search?pretty
```

## Features

- **Real-time CDC** — captures INSERT / UPDATE / DELETE from PostgreSQL WAL with zero polling
- **Idempotency** — LSN-based deduplication via Redis (24-hour TTL) prevents double-processing
- **Category enrichment** — product events are enriched with category names before indexing
- **Fault tolerance** — `@RetryableTopic` with exponential backoff (1s → 5s → 30s) and Dead Letter Queue
- **Schema evolution** — `@JsonIgnoreProperties(ignoreUnknown = true)` means new DB columns never break the pipeline
- **Soft deletes** — DELETE operations set `is_deleted: true` in Elasticsearch instead of removing the document
- **Observability** — Prometheus metrics (`cdc_events_processed_total`, `cdc_events_error_total`, `cdc_processing_duration_seconds`)

## Test Scenarios

```bash
# INSERT
docker exec datasync-postgres psql -U postgres -d ecommerce -c \
  "INSERT INTO products (name, price, stock, category_id) VALUES ('Test Product', 99.99, 10, 1);"

# UPDATE
docker exec datasync-postgres psql -U postgres -d ecommerce -c \
  "UPDATE products SET price = 79.99 WHERE name = 'Test Product';"

# DELETE
docker exec datasync-postgres psql -U postgres -d ecommerce -c \
  "DELETE FROM products WHERE name = 'Test Product';"

# Schema evolution — pipeline must not crash
docker exec datasync-postgres psql -U postgres -d ecommerce -c \
  "ALTER TABLE products ADD COLUMN brand VARCHAR(100);"
```

## Monitoring

Open Grafana at http://localhost:3000 → **DataSync Pipeline** dashboard.

Key panels:
- Processed Events — total CDC events handled
- Error Rate — failed events per second
- Duplicate Events — idempotency hits
- Processing Duration p99 — end-to-end latency

## Project Structure

```
Datasync/
├── docker-compose.yml
├── docker/
│   ├── kafka-connect/Dockerfile   # Debezium plugin installation
│   └── postgres/init.sql          # Schema, seed data, replication setup
├── connectors/
│   └── debezium-postgres-connector.json
├── transformation-service/        # Spring Boot — Kafka consumer + ES writer
├── sync-api-service/              # Spring Boot — pipeline health REST API
├── monitoring/
│   ├── prometheus.yml
│   └── grafana/
│       ├── dashboards/
│       └── provisioning/
└── scripts/
    └── deploy-connectors.sh
```

## License

MIT
