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

## 2. Diagramme de classes global

```mermaid
classDiagram
  class Client {
    UUID id
    String nom
    String adresse
    String email
    String telephone
  }
  class Categorie {
    UUID id
    String nom
    String description
  }
  class Produit {
    UUID id
    String nom
    BigDecimal prix
    int stock
    EtatProduit etat
  }
  class Commande {
    UUID id
    Instant dateCommande
    LocalDate dateLivraison
    String adresseLivraison
    StatutCommande statut
  }
  class LigneCommande {
    UUID id
    int quantite
    BigDecimal prixUnitaire
    BigDecimal remise
  }
  Categorie "1" <-- "0..*" Produit
  Client "1" <-- "0..*" Commande
  Commande "1" *-- "1..*" LigneCommande
  Produit "1" <-- "0..*" LigneCommande
```

Les services utilisent des identifiants pour leurs références inter-domaines.
Les lignes d’une commande conservent le prix au moment de la création.
La remise est une fraction de 0 à 1. Chaque montant de ligne est arrondi au centime.
