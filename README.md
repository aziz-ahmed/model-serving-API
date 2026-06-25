# ML Serving Engine

A **production-grade ML model serving API** built with Java 21, Spring Boot, ONNX Runtime, and Apache Kafka.

This project demonstrates how to serve machine learning models trained in Python at production scale using a Java backend — covering synchronous REST inference, async event-driven inference via Kafka, response caching, Prometheus metrics, and Docker containerization.

---

## Architecture

```
┌────────────┐     POST /predict      ┌──────────────────────┐
│   Client   │ ─────────────────────▶ │  Spring Boot API     │
└────────────┘                        │  (PredictionController)│
                                      └──────────┬───────────┘
                                                 │
                              ┌──────────────────┼──────────────────┐
                              │                  │                  │
                       ┌──────▼──────┐   ┌───────▼──────┐  ┌──────▼──────┐
                       │ Caffeine    │   │ ONNX Runtime │  │   Kafka     │
                       │ Cache Layer │   │ (Inference)  │  │  Producer   │
                       └─────────────┘   └──────────────┘  └──────┬──────┘
                                                                   │
                                                          ┌────────▼────────┐
                                                          │  Kafka Consumer  │
                                                          │ (Async Inference)│
                                                          └──────────────────┘
```

---

## Features

- **Synchronous inference** via `POST /api/v1/predict`
- **Asynchronous inference** via Kafka (`POST /api/v1/predict/async`)
- **Response caching** with Caffeine (10-minute TTL, 1000 entry max)
- **Input validation** with Spring Validation + descriptive error responses
- **Prometheus metrics** at `/actuator/prometheus`
- **Health checks** at `/actuator/health`
- **Latency tracking** via Micrometer timers
- **Dockerized** with multi-stage build
- **ONNX Runtime** — serve models trained in Python (sklearn, XGBoost, PyTorch)

---

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Java 21 |
| Framework | Spring Boot 3.2 |
| ML Runtime | ONNX Runtime 1.16 |
| Messaging | Apache Kafka |
| Caching | Caffeine |
| Metrics | Micrometer + Prometheus |
| Containerization | Docker + Docker Compose |

---

## Getting Started

### Prerequisites
- Java 21+
- Maven 3.8+
- Docker & Docker Compose
- Python 3.8+ (for model training only)

### 1. Train and Export the Model

```bash
cd scripts
pip install scikit-learn skl2onnx numpy
python train_and_export.py
```

This trains a Logistic Regression classifier on the Iris dataset and exports it to `models/model.onnx`.

### 2. Start Infrastructure

```bash
docker-compose up -d zookeeper kafka
```

### 3. Run the API

```bash
mvn spring-boot:run
```

The API will be available at `http://localhost:8080`.

---

## API Reference

### Synchronous Prediction

```bash
POST /api/v1/predict
Content-Type: application/json

{
  "features": [5.1, 3.5, 1.4, 0.2],
  "requestId": "req-001"
}
```

**Response:**
```json
{
  "requestId": "req-001",
  "probabilities": [0.97, 0.02, 0.01],
  "predictedClass": 0,
  "modelVersion": "1.0.0",
  "latencyMs": 8,
  "timestamp": "2024-01-15T10:30:00Z",
  "source": "sync"
}
```

### Async Prediction (Kafka)

```bash
POST /api/v1/predict/async
Content-Type: application/json

{
  "features": [5.1, 3.5, 1.4, 0.2],
  "requestId": "req-002"
}
```

**Response:**
```json
{
  "status": "queued",
  "requestId": "req-002",
  "message": "Your request is being processed asynchronously via Kafka."
}
```

### Model Info

```bash
GET /api/v1/model/info
```

### Health & Metrics

```bash
GET /actuator/health
GET /actuator/metrics
GET /actuator/prometheus
```

---

## Running with Docker

```bash
# Build and run everything
docker-compose up --build

# Tear down
docker-compose down
```

---

## Project Structure

```
ml-serving-engine/
├── src/
│   ├── main/java/com/mlserving/
│   │   ├── MLServingApplication.java
│   │   ├── controller/
│   │   │   ├── PredictionController.java
│   │   │   └── GlobalExceptionHandler.java
│   │   ├── service/
│   │   │   ├── ModelInferenceService.java
│   │   │   ├── KafkaProducerService.java
│   │   │   └── KafkaConsumerService.java
│   │   ├── model/
│   │   │   ├── PredictionRequest.java
│   │   │   └── PredictionResponse.java
│   │   └── config/
│   │       ├── CacheConfig.java
│   │       └── KafkaConfig.java
│   └── resources/
│       └── application.yml
├── scripts/
│   └── train_and_export.py
├── models/                    # ONNX model files go here
├── Dockerfile
├── docker-compose.yml
└── pom.xml
```

---

## Environment Variables

| Variable | Default | Description |
|---|---|---|
| `MODEL_PATH` | `models/model.onnx` | Path to ONNX model file |
| `MODEL_VERSION` | `1.0.0` | Model version string |
| `MODEL_INPUT_SIZE` | `4` | Number of input features |
| `KAFKA_BOOTSTRAP_SERVERS` | `localhost:9092` | Kafka broker address |
| `PORT` | `8080` | Server port |

---

## Roadmap

- [ ] Model A/B testing with traffic splitting
- [ ] Redis-backed async result store (for polling)
- [ ] gRPC endpoint alongside REST
- [ ] Model hot-reload without restart
- [ ] Grafana dashboard for inference metrics

---

## Author

Built as a portfolio project demonstrating ML infrastructure engineering with Java.
