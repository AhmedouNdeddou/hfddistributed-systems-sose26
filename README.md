# 🚗 Connected Cars – Verteilte Systeme Praktikum

**Gruppe 26**  
**Sommersemester 2026**  
**Hochschule Fulda – Prof. Dr.-Ing. Christoph König**

---

## 📌 Projektübersicht

Dieses Projekt simuliert ein **Connected-Cars-System** mit Sensoren, einer zentralen Steuereinheit (CCU) und einem Service-Provider. Es wurde im Rahmen des Praktikums "Verteilte Systeme" entwickelt und deckt die folgenden Technologien ab:

- **Aufgabe 1:** UDP-Sockets & HTTP/REST-API (native Implementierung)
- **Aufgabe 2:** gRPC (Remote Procedure Calls) & Persistenz
- **Aufgabe 3:** MQTT (Message-Oriented Middleware)

---

## 🏗️ Systemarchitektur

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                         GESAMTARCHITEKTUR                                  │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  ┌──────────────┐    UDP/MQTT ┌─────────────────┐    gRPC    ┌─────────────┐│
│  │   Sensoren   │ ──────────▶ │      CCU        │ ─────────▶ │  RPC-Server ││
│  │  (Tank,      │   JSON      │  (Zentrale)     │   Protobuf │ (Service    ││
│  │   Speed,     │             │                 │            │  Provider)  ││
│  │   Odometer,  │             │  - Cache        │            │             ││
│  │   Traffic)   │             │  - Historie     │            │  - JSON-    ││
│  └──────────────┘             │  - HTTP-API     │            │    Datei    ││
│                                └─────────────────┘            └─────────────┘│
│                                         │                                  │
│                                         ▼                                  │
│                                ┌─────────────────┐                         │
│                                │   Browser/curl  │                         │
│                                │   (Dashboard)   │                         │
│                                └─────────────────┘                         │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

---

## 📦 Technologien

| Technologie | Verwendung |
|-------------|------------|
| **Java 17** | Programmiersprache |
| **Maven** | Build-Tool |
| **UDP-Sockets** | Aufgabe 1 – Sensor-Kommunikation |
| **HTTP (nativ)** | Aufgabe 1 – REST-API |
| **gRPC / Protobuf** | Aufgabe 2 – RPC-Kommunikation |
| **Jackson** | JSON-Serialisierung |
| **JUnit 5** | Unit- und Performance-Tests |
| **Docker / Docker-Compose** | Containerisierung |
| **Eclipse Mosquitto** | Aufgabe 3 – MQTT-Broker |
| **Eclipse Paho** | Aufgabe 3 – MQTT-Client |

---

## 📁 Projektstruktur

```
Aufgabe1/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   ├── ccu/
│   │   │   │   ├── CCUReceiver.java          # UDP + HTTP + gRPC-Client
│   │   │   │   └── CCUReceiverMQTT.java      # MQTT-Version (Aufgabe 3)
│   │   │   ├── common/
│   │   │   │   └── SensorData.java           # Datenmodell
│   │   │   ├── rpc/
│   │   │   │   ├── SensorServer.java         # gRPC-Server
│   │   │   │   └── SensorStorage.java        # Persistenz
│   │   │   └── sensor/
│   │   │       ├── UDPSender.java            # UDP-Sender
│   │   │       ├── UDPSensor.java            # UDP-Sensor (Aufgabe 1)
│   │   │       └── MQTTSensor.java           # MQTT-Sensor (Aufgabe 3)
│   │   └── proto/
│   │       └── sensor_service.proto          # gRPC-Vertrag
│   └── test/
│       └── java/
│           ├── ccu/
│           │   └── PerformanceTest.java      # HTTP-Performance-Test
│           ├── common/
│           │   └── SensorDataTest.java       # Unit-Test
│           └── rpc/
│               └── RPCPerformanceTest.java   # gRPC-Performance-Test
├── data/                                     # Persistenz-Daten
├── Dockerfile                                # Aufgabe 1
├── Dockerfile.ccu                            # CCU-Container
├── Dockerfile.rpc-server                     # RPC-Server-Container
├── docker-compose.yml                        # Aufgabe 1+2
├── docker-compose.mqtt.yml                   # Aufgabe 3
├── LICENSE                                   # MIT-Lizenz
├── pom.xml                                   # Maven-Konfiguration
└── README.md                                 # Diese Datei
```

---

## 🚀 Installation & Setup

### 1. Voraussetzungen

- **Java 17** oder höher
- **Maven** (oder integriert in IntelliJ)
- **Docker** & **Docker-Compose**
- **Git** (für Repository-Zugriff)

### 2. Repository klonen

```bash
git clone https://git-ce.rwth-aachen.de/hfd-distributed-systems-sose26/group26.git
cd group26
```

### 3. JAR bauen

```bash
# Windows (PowerShell)
.\apache-maven-3.9.15\bin\mvn clean package -DskipTests

# Linux/macOS
./apache-maven-3.9.15/bin/mvn clean package -DskipTests
```

---

## 🐳 Docker-Ausführung

### Aufgabe 1 + 2 (UDP + HTTP + gRPC)

```bash
# Container starten
docker-compose up --build

# Im Hintergrund starten
docker-compose up -d

# Container stoppen
docker-compose down
```

### Aufgabe 3 (MQTT)

```bash
# MQTT-Broker + Sensoren + CCU starten
docker-compose -f docker-compose.mqtt.yml up --build

# Im Hintergrund starten
docker-compose -f docker-compose.mqtt.yml up -d

# Container stoppen
docker-compose -f docker-compose.mqtt.yml down
```

---

## 🧪 Tests ausführen

```bash
# Alle Tests (Aufgabe 1 + 2)
.\apache-maven-3.9.15\bin\mvn test "-Dmaven.test.skip=false"

# Nur Aufgabe 1 (SensorDataTest + PerformanceTest)
.\apache-maven-3.9.15\bin\mvn test "-Dtest=SensorDataTest,PerformanceTest" "-Dmaven.test.skip=false"

# Nur Aufgabe 2 (RPCPerformanceTest)
.\apache-maven-3.9.15\bin\mvn test "-Dtest=RPCPerformanceTest" "-Dmaven.test.skip=false"
```

---

## 🌐 HTTP-Endpunkte (REST-API)

Die CCU stellt folgende Endpunkte bereit (Port `8080` für UDP-Version, `8081` für MQTT-Version):

| Endpunkt | Methode | Beschreibung |
|----------|---------|--------------|
| `/` | GET | HTML-Dashboard |
| `/status` | GET | Text-Liste aller Sensoren |
| `/sensors` | GET | JSON aller Sensoren |
| `/sensor/{id}` | GET | JSON eines Sensors |
| `/history` | GET | JSON der gesamten Historie |
| `/history/{id}` | GET | JSON der Historie eines Sensors |

**Beispiele:**

```bash
curl http://localhost:8080/status
curl http://localhost:8080/sensors
curl http://localhost:8080/sensor/Tank
curl http://localhost:8080/history
```

---

## 📡 Aufgabe 1 – UDP & HTTP (Erklärung)

### Sensoren (`UDPSensor.java`)
- Simulieren Fahrzeugsensoren (Tank, Speed, Odometer, Traffic)
- Senden alle 2 Sekunden JSON-Daten per UDP an die CCU
- UDP gewählt wegen Geschwindigkeit und geringem Overhead

### CCUReceiver (`CCUReceiver.java`)
- Empfängt UDP-Pakete auf Port 5005
- Speichert Daten in Cache + Historie (ConcurrentHashMap)
- Bietet native HTTP-API (Port 8080) ohne externe Bibliotheken
- Enthält HTML-Dashboard für visuelle Darstellung

### HTTP-API
- Vollständig selbst geschrieben (kein Spring oder Jetty)
- Unterstützt GET, andere Methoden → 405
- Liest komplette HTTP-Requests (inkl. Header)

---

## 🔗 Aufgabe 2 – gRPC & Persistenz (Erklärung)

### gRPC-Service (`sensor_service.proto`)
- Definiert den Vertrag zwischen CCU und RPC-Server
- Service: `SendSensorData(SensorUpdateRequest) returns (SensorUpdateResponse)`
- Typsicher, effizient, sprachunabhängig

### RPC-Server (`SensorServer.java`)
- Läuft auf Port 9090
- Empfängt gRPC-Requests von der CCU
- Speichert Daten persistent mit `SensorStorage.java`

### Persistenz (`SensorStorage.java`)
- Speichert Daten in `sensor_history.json`
- Verwendet Jackson für JSON-Serialisierung
- Docker-Volume für Persistenz auf dem Host

### gRPC-Client in CCU
- Sendet alle 5 Sekunden die aktuellen Sensordaten
- Adresse wird über Umgebungsvariablen gesteuert (`RPC_HOST`, `RPC_PORT`)

---

## 📨 Aufgabe 3 – MQTT (Erklärung)

### Warum MQTT?
- UDP ist nicht skalierbar für viele Sensoren
- MQTT bietet Publish/Subscribe-Modell
- Entkopplung von Sensoren und CCU
- QoS-Level für zuverlässige Zustellung

### MQTT-Broker (Mosquitto)
- Läuft als Docker-Container
- Verwaltet alle Topics und Nachrichten
- Port: `1883` (MQTT)

### MQTT-Sensor (`MQTTSensor.java`)
- Publisht Daten auf Topics (`sensors/tank`, `sensors/speed`, ...)
- Verwendet Eclipse Paho MQTT-Client

### CCUReceiverMQTT (`CCUReceiverMQTT.java`)
- Subscribed auf `sensors/#`
- Empfängt Nachrichten über Callback
- Cache + Historie bleiben unverändert
- HTTP-API bleibt identisch (Port 8081)

### Topics
```
sensors/tank
sensors/speed
sensors/odometer
sensors/traffic
```

---

## 🧪 Testergebnisse

```text
=== PERFORMANCE TEST (HTTP) ===
Requests: 200
Erfolgreich: 200
Fehlgeschlagen: 0
Dauer: 359 ms
Requests/Sekunde: 557,10
Ø Antwortzeit: 16,8 ms

=== gRPC PERFORMANCE TEST ===
Requests: 100
Erfolgreich: 100
Fehlgeschlagen: 0
Dauer: 1148 ms
Durchsatz: 87,11 req/s

Tests run: 4, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## 📊 Vergleich UDP vs. MQTT

| Kriterium | UDP (Aufgabe 1) | MQTT (Aufgabe 3) |
|-----------|-----------------|------------------|
| **Zuverlässigkeit** | ❌ Verlust möglich | ✅ QoS-Level (garantiert) |
| **Skalierbarkeit** | ❌ Begrenzt | ✅ Beliebig viele Sensoren |
| **Entkopplung** | ❌ Direkt verbunden | ✅ Über Broker entkoppelt |
| **Bidirektional** | ❌ Nur Sensor → CCU | ✅ Fahrzeug ↔ Cloud |
| **Offline-Nachrichten** | ❌ Nicht möglich | ✅ Broker puffert |

---

## 📌 Lizenz

MIT License – siehe [LICENSE](LICENSE)

---

## 👥 Gruppe 26

- **Ahmedou N'Deddou** (GitLab: @ahmedou.n-deddou)

---

## 📚 Quellen

- [gRPC Documentation](https://grpc.io/docs/)
- [Eclipse Paho MQTT Client](https://www.eclipse.org/paho/)
- [Docker Documentation](https://docs.docker.com/)
- [Jackson JSON](https://github.com/FasterXML/jackson)

---

**Viel Erfolg mit dem Projekt!** 🚀