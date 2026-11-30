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

## 3. Axon Server et Kafka

Le fichier `infra/compose.infra.yml` configure Axon Server en mode standalone
et un broker Kafka en mode KRaft. Les événements métier restent dans Axon.
Kafka reçoit les créations de commandes destinées aux statistiques. Les volumes
conservent le journal Axon, les données Kafka et les projections MySQL.

```sh
docker compose up -d axon kafka mysql
```

## 4. Customer Service

`customer-command` reçoit les créations et les modifications. L’agrégat
émet `CustomerSaved`. `customer-query` consomme cet événement et met à
jour le client dans `customer_read`. Les champs requis et le format
de l’adresse e-mail sont contrôlés.

## 5. Inventory Service

`inventory-command` gère les catégories et les produits à travers deux
agrégats. Un produit référence une catégorie existante. Les états du produit
sont `DISPONIBLE`, `RUPTURE`, `PRODUCTION` et `ABANDON`.
Un produit disponible doit avoir un stock positif. Le stock d’un produit
en rupture doit être nul. `inventory-query` maintient le catalogue dans
`inventory_read`.

## 6. Order Service

Le service d’écriture vérifie les références client et produit auprès des
projections. Il prend le prix du catalogue et contrôle la quantité et la
remise demandées. Une ligne par produit est autorisée. Le total est la
somme des montants de ligne, arrondis à deux décimales.

```mermaid
stateDiagram-v2
  [*] --> CREEE
  CREEE --> ACTIVEE
  CREEE --> ABANDONNEE
  ACTIVEE --> EN_PREPARATION
  ACTIVEE --> ABANDONNEE
  EN_PREPARATION --> EXPEDIEE
  EN_PREPARATION --> ABANDONNEE
  EXPEDIEE --> LIVREE
  LIVREE --> [*]
  ABANDONNEE --> [*]
```

`OrderCreated` initialise l’agrégat et `OrderStatusChanged` porte une
transition valide. `order-query` applique les deux événements à `order_read`.
La vérification du stock utilise une lecture du catalogue au moment de la
création. Le stock est administré dans Inventory et une réservation concurrente
nécessiterait un processus dédié. Le périmètre de l’examen couvre la prise
de commande et son suivi.

### API HTTP

| Méthode | Chemin | Effet |
| --- | --- | --- |
| POST | `/api/customers` | Créer un client |
| PATCH | `/api/customers/{id}` | Mettre à jour un client |
| POST | `/api/categories` | Créer une catégorie |
| PATCH | `/api/categories/{id}` | Mettre à jour une catégorie |
| POST | `/api/products` | Créer un produit |
| PATCH | `/api/products/{id}` | Mettre à jour un produit |
| POST | `/api/orders` | Créer une commande |
| PATCH | `/api/orders/{id}/status` | Appliquer une transition |
| GET | `/api/{customers,categories,products,orders}` | Lister les projections |
| GET | `/api/{customers,categories,products,orders}/{id}` | Consulter une projection |
| GET | `/api/analytics/orders` | Lire les dernières fenêtres d’analyse |

Les écritures acceptées renvoient HTTP 202 et un identifiant. Les lectures
peuvent suivre avec un léger délai. Les commandes de création attendent
que les références nécessaires apparaissent dans leurs listes.

Exemple de corps JSON pour la création d’une commande, avec les identifiants
du catalogue et une date de livraison future à adapter.

```json
{
  "customerId": "a5ca722f-c6b9-4b9f-954b-6bec5c429b5d",
  "dateLivraison": "2027-12-01",
  "adresseLivraison": "1 rue Exemple",
  "lignes": [
    { "productId": "f49e2a0e-77a1-414e-9d0a-d9a5dc44e8fd", "quantite": 2, "remise": 0.10 }
  ]
}
```

## 7. Services techniques

Eureka reçoit les inscriptions des processus et fournit les cibles au Gateway.
Le Gateway route les lectures et les écritures vers des applications distinctes.
Spring Cloud Config sert les paramètres partagés depuis `config-repo` en
mode natif. Le déploiement de démonstration publie le Gateway, l’interface
et Keycloak sur la boucle locale. Les autres services restent sur le réseau Compose.

## 8. Statistiques Kafka Streams

Un processeur Axon indépendant transmet les créations au sujet
`orders.created`. Il attend l’accusé de réception de Kafka avant d’avancer.
Un redémarrage entre l’envoi et l’avancement du jeton Axon peut produire un
doublon, filtré par identifiant de commande dans le store Kafka Streams.

Les fenêtres sont fixes, non chevauchantes, de cinq secondes, calculées
selon l’horodatage métier. Une tolérance de dix secondes en temps de flux
accepte les événements arrivés en retard. Chaque fenêtre non vide contient
un nombre et une somme en décimal. Les mises à jour vont vers
`orders.metrics.5s`. L’API renvoie au plus douze fenêtres disponibles dans
le store local de l’unique instance du service d’analyse.

## 9. Frontend React

Cinq vues couvrent les commandes, les clients, les catégories, les produits
et les mesures. Le formulaire de commande accepte plusieurs lignes et
présente les actions autorisées selon le statut courant. Les listes se
rafraîchissent pour suivre les projections asynchrones. La vue Analyse
interroge l’API toutes les deux secondes.

## 10. Authentification

Le client public `exam-web` utilise OIDC, le flux Authorization Code et
PKCE S256. Le frontend envoie le JWT au Gateway. Spring Security vérifie
la signature, l’émetteur, la durée de validité et l’audience `exam-api`.
Pour un déploiement au-delà de la démonstration locale, utiliser HTTPS,
des comptes et secrets propres au déploiement et remplacer le mode
Keycloak `start-dev`.

## 11. Déploiement et scénario de démonstration

```sh
docker compose config --quiet
docker compose up --build -d
docker compose ps -a
```

1. Vérifier qu’un GET non authentifié sur
   `http://localhost:8080/api/customers` reçoit HTTP 401.
2. Sur [l’interface](http://localhost:3000), se connecter comme `demo`
   avec le mot de passe de démonstration du README.
3. Créer un client, une catégorie et deux produits disponibles à 100,00
   et 25,00. Attendre leur apparition dans les listes.
4. Passer une commande avec deux unités du premier produit à 10 % de remise
   et trois du second sans remise. Vérifier le montant de 255,00.
5. Activer la commande, la préparer, l’expédier, puis la livrer.
6. Consulter **Analyse**. Vérifier la présence d’une commande et d’un
   montant de 255,00 pour la fenêtre de création, sur une base vide.
   Les changements de statut gardent ce résultat inchangé.

### Références techniques

- [Axon Framework 4.11, Event Bus et Event Store](https://docs.axoniq.io/axon-framework-reference/4.11/events/infrastructure/)
- [Spring Cloud, correspondances entre versions Spring Cloud et Spring Boot](https://spring.io/projects/spring-cloud)
