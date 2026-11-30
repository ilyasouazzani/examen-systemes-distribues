# Gestion distribuée des commandes

## 1. Architecture technique

```mermaid
flowchart LR
  React -->|OIDC PKCE| Keycloak
  React --> Gateway
  Gateway --> Eureka
  Gateway -->|POST et PATCH| Commandes
  Gateway -->|GET| Lectures
  Commandes --> Axon[Axon Server]
  Axon --> Lectures
  Lectures --> MySQL
  Axon --> Bridge[Publication des commandes créées]
  Bridge --> Kafka
  Kafka --> Streams[Kafka Streams]
  Gateway --> Streams
  Config[Spring Cloud Config] -.-> Gateway
  Config -.-> Commandes
  Config -.-> Lectures
```

Les trois domaines ont chacun deux processus autonomes. Axon reconstruit les
agrégats à partir du journal. Chaque processus de lecture consomme le journal
et maintient sa projection MySQL. Un GET peut refléter un état antérieur
pendant le temps de propagation.
