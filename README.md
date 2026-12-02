# Otmane Inventory

API REST de gestion des stocks pour les PME: articles, mouvements de stock, alertes de réapprovisionnement, ventes et tableau de bord.

Projet de stage, Programmation Web et Mobile (Sujet 4). Étudiant: Otmane Smail. Superviseur: M. Safouen Bani.

## Fonctionnalités

- Gestion des articles et des catégories
- Mouvements de stock (entrée, sortie, ajustement) avec mise à jour automatique de la quantité
- Alertes de réapprovisionnement (LOW, CRITICAL, OUT_OF_STOCK)
- Ventes: le stock baisse automatiquement, et une vente est tout ou rien
- Tableau de bord des ventes par produit, par date et par catégorie
- Sécurité: authentification HTTP Basic, rôles ADMIN et STAFF
- Documentation interactive (Swagger UI)

## Technologies

Java 17, Spring Boot 4.0.9, Spring Data JPA, Spring Security, MySQL (MariaDB via XAMPP en développement), springdoc-openapi, JUnit 5, Mockito, H2, Maven.

## Prérequis

- JDK 17 ou plus récent
- XAMPP (MySQL démarré) ou MySQL 8
- Git

## Démarrage

1. Cloner le dépôt: `git clone https://github.com/otmane47/otmane-inventory.git`
2. Démarrer MySQL (XAMPP) et créer la base: `CREATE DATABASE otmane_inventory;`
3. Vérifier `src/main/resources/application.properties` (utilisateur `root`, mot de passe vide avec XAMPP).
4. Lancer l'application: `.\mvnw.cmd spring-boot:run`
5. Ouvrir http://localhost:8080/swagger-ui.html

## Comptes de démonstration

| Utilisateur | Rôle | Droits |
| --- | --- | --- |
| admin | ADMIN | Tous les droits |
| staff | STAFF | Lecture, mouvements de stock et ventes |

Les mots de passe par défaut sont dans `application.properties` (propriétés `app.security.*`). Pour les changer, définir les variables d'environnement `ADMIN_PASSWORD` et `STAFF_PASSWORD`.

## Endpoints

| Méthode | URL | Rôles |
| --- | --- | --- |
| GET | `/api/articles`, `/api/articles/{id}` | ADMIN, STAFF |
| POST, PUT, DELETE | `/api/articles` | ADMIN |
| GET | `/api/categories` | ADMIN, STAFF |
| POST | `/api/categories` | ADMIN |
| GET | `/api/movements`, `/api/movements/article/{id}` | ADMIN, STAFF |
| POST | `/api/movements` | ADMIN, STAFF |
| GET | `/api/alerts` | ADMIN, STAFF |
| GET, POST | `/api/sales` | ADMIN, STAFF |
| GET | `/api/dashboard?from=AAAA-MM-JJ&to=AAAA-MM-JJ` | ADMIN, STAFF |

Documentation complète: Swagger UI et fichier `docs/openapi.json`.

## Base de données

```mermaid
erDiagram
    CATEGORY ||--o{ ARTICLE : contient
    ARTICLE ||--o{ STOCK_MOVEMENT : "a des mouvements"
    ARTICLE ||--o{ SALE_ITEM : "est vendu dans"
    SALE ||--|{ SALE_ITEM : regroupe

    CATEGORY {
        bigint id PK
        varchar name UK
    }
    ARTICLE {
        bigint id PK
        varchar name
        varchar reference UK
        decimal price
        int quantity
        int alert_threshold
        bigint category_id FK
    }
    STOCK_MOVEMENT {
        bigint id PK
        bigint article_id FK
        varchar type
        int quantity
        datetime movement_date
        varchar note
    }
    SALE {
        bigint id PK
        datetime sale_date
        decimal total_amount
    }
    SALE_ITEM {
        bigint id PK
        bigint sale_id FK
        bigint article_id FK
        int quantity
        decimal unit_price
    }
```

## Tests

`.\mvnw.cmd test`

## Structure

- `controller`: les points d'entrée de l'API
- `service`: la logique métier
- `repository`: l'accès à la base de données
- `model`: les entités
- `dto`: les objets échangés avec l'API
- `config`: sécurité et documentation
- `exception`: gestion des erreurs
-
## Déploiement

L'application se déploie sous la forme d'un JAR exécutable, configuré par variables d'environnement.

1. Construire le JAR: `.\mvnw.cmd clean package`
2. Définir les variables d'environnement:
    - `ADMIN_PASSWORD` et `STAFF_PASSWORD` (obligatoires)
    - `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` (facultatives, valeurs de développement par défaut)
3. Lancer: `java -jar target\inventory-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod`

En mode `prod`, l'application refuse de démarrer sans les mots de passe, et les mots de passe de démonstration ne fonctionnent plus.