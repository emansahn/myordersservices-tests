# MyOrders : Projet 2, tests unitaires et d'intégration

Microservices : `customer` (8082), `product` (8081), `order` (8083), `api-gateway` (8080), `discovery-server` (8761).
Prérequis : JDK 17 et Maven. Docker est optionnel (TestContainers).

## Lancer les tests 1 à 4

```
mvn clean install
```

Utiliser `install` et non `test` : les tests de contrat de `order` lisent dans `~/.m2` les stubs que `product` et `customer` viennent d'y installer.
PostgreSQL et Eureka ne sont pas nécessaires : ces tests utilisent H2 en mémoire.

## Correspondance avec l'énoncé

| Exigence | Classes | Outils |
|---|---|---|
| 1. Tests unitaires | `CustomerServiceTest`, `ProductServiceTest`, `OrderServiceTest` | JUnit 5, Mockito, AssertJ |
| 2. Tests d'intégration | `CustomerIntegrationTest`, `ProductIntegrationTest`, `OrderIntegrationTest` ; `OrderPostgresTest` (optionnel) | @SpringBootTest, H2, TestContainers |
| 3. Tests API REST | `*ControllerTest` (statuts, JSON, validations), `*ApiTest` (vrai serveur HTTP) | MockMvc, RestAssured |
| 4. Tests de contrat | Contrats dans `customer` et `product` (`src/test/resources/contracts`) ; consommateur : `ServiceContractsTest` dans `order` | Spring Cloud Contract |
| 5. Tests end-to-end | `e2e-tests` : `OrderJourneyTest` | TestRestTemplate via l'API Gateway |
| 6. Tests de performance | `performance/orders-load-test.jmx` | JMeter |

- **Authentification** : l'application n'en a pas, il n'y a donc rien à tester sur ce point.
- **Selenium / Cypress** : non utilisés, car l'application n'a pas de front web.
- **OrderPostgresTest** est ignoré automatiquement si Docker n'est pas démarré.

## Tests de contrat : le principe

1. `product` et `customer` décrivent leurs réponses dans des fichiers YAML.
2. Le plugin génère un test (`ContractVerifierTest`) qui vérifie que le vrai contrôleur respecte ces fichiers.
3. Les mêmes fichiers deviennent des stubs HTTP. `order` appelle ces stubs avec ses vrais clients Feign.

Si un service change son format JSON, le build échoue avant le déploiement.

## Lancer les tests end-to-end (5)

1. Démarrer PostgreSQL, avec les bases `customer`, `product` et `order` (identifiants dans les `application.yml`).
2. Démarrer les cinq applications, dans IntelliJ ou chacune dans un terminal, `discovery-server` en premier :

```
java -jar discovery-server/target/discovery-server-1.0-SNAPSHOT.jar
java -jar customer/target/customer-1.0-SNAPSHOT.jar
java -jar product/target/product-1.0-SNAPSHOT.jar
java -jar order/target/order-1.0-SNAPSHOT.jar
java -jar api-gateway/target/api-gateway-1.0-SNAPSHOT.jar
```

3. Attendre que les services apparaissent sur http://localhost:8761, puis encore environ 30 secondes.
4. Lancer :

```
mvn -pl e2e-tests test -De2e=true
```

Sans `-De2e=true`, ces tests sont ignorés.

## Lancer le test de performance (6)

Avec les cinq applications démarrées et JMeter installé :

```
jmeter -n -t performance/orders-load-test.jmx -l performance/results.jtl -e -o performance/results-report -Jusers=50 -Jrampup=10 -Jloops=20 -JmaxMs=2000
```

Le rapport s'ouvre avec `performance/results-report/index.html`. Avant de relancer, supprimer `results.jtl` et `results-report`.
Une requête échoue si le statut est incorrect ou si la réponse dépasse `maxMs` millisecondes.
Le test ajoute des commandes dans la base : utiliser une base de développement.

## Défauts trouvés et corrigés dans l'application

| Défaut | Avant | Après |
|---|---|---|
| PUT d'une commande | les anciens articles restaient en base | ils sont remplacés (`orphanRemoval`) |
| `toString` / `hashCode` d'une commande | `StackOverflowError` (boucle Order et OrderItem) | relation inverse exclue |
| DELETE d'un client ou produit inconnu | 500 | 404 |
| PUT d'un produit inconnu | 500 | 404 |
| PUT d'un client inconnu | créait un nouveau client | 404 |
| Champs vides, email invalide, quantité négative | acceptés (201) | 400 (`@Valid`) |
| Commande sans `orderItems` | 500 | 400 |
