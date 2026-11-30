# Examen blanc de systèmes distribués

Application de gestion des commandes avec Spring Cloud, Axon Server, MySQL,
Kafka Streams, React et Keycloak.

## Démarrage local

1. Démarrer Docker et vérifier que le moteur Linux répond à `docker info`.
2. À la racine du dépôt, lancer `docker compose up --build -d`.
3. Ouvrir [Gestion des commandes](http://localhost:3000). Se connecter avec
   `demo` et `examen-local-123`.
4. Créer un client, une catégorie puis un produit disponible. Après leur
   apparition dans les listes, créer une commande et consulter l’onglet **Analyse**.

Les identifiants sont réservés à la démonstration sur la machine locale.
Pour diagnostiquer le démarrage, utiliser `docker compose ps -a` et
`docker compose logs --tail=100`. Arrêter avec `docker compose down` pour
conserver les volumes de données.

## Vérifications

```sh
mvn verify
npm --prefix frontend ci
npm --prefix frontend run build
docker compose config --quiet
```

Le [rapport technique](rapport.md) contient les onze réponses, les interfaces,
les règles métier et un scénario de démonstration.
