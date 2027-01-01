# E-Bank — Architecture microservices agentique

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-4.1.1-231F20?logo=apachekafka&logoColor=white)
![Kafka Streams](https://img.shields.io/badge/Kafka_Streams-4.2.2-231F20?logo=apachekafka&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-22.3-DD0031?logo=angular&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

Projet de groupe du module Architecture JEE et Java avancé, encadré par Mohamed YOUSSFI.

E-Bank est une application bancaire en microservices : comptes et opérations, analyse en temps réel avec Kafka,
demandes de crédit depuis Angular ou Telegram, et chatbot relié aux services par MCP.

## Équipe et répartition

| Partie | Réalisée par | Contenu | État |
|:---:|---|---|---|
| [1](#partie-1) | Mohammed Amine EL BOUKBIRI | Opérations de débit et de crédit, Kafka, service d'analyse et son tableau de bord | Terminée |
| [2](#partie-2) | Oussama BOUSTANE | Service de crédit, outils MCP, écrans client et conseiller, tableau de bord des demandes | Terminée |
| [3](#partie-3) | Abdelmoghit EL AZZOUZI | Dépôt et suivi via Telegram, relevés mensuels avec Spring Batch | Terminée |
| 4 | Marouane MOUAOUIYA | Keycloak, sécurité des services, Config Service, `docker-compose` complet, schéma d'architecture | À venir |

---

<a id="partie-1"></a>

# E-Bank — Partie 1 : Opérations bancaires et analyse en temps réel avec Kafka

**Réalisé par :** Mohammed Amine EL BOUKBIRI

**Branche :** `Amine_Branch`

---

## Présentation

Cette partie ajoute les opérations de débit et de crédit au projet E-Bank, puis les analyse en temps réel.

Chaque opération enregistrée par `ebank-service` est publiée dans Apache Kafka. Le nouveau microservice
`analytics-service` consomme ces événements avec Kafka Streams et calcule des statistiques par compte et par
période. Un tableau de bord Angular les affiche et s'actualise automatiquement.

## Travail réalisé

- [x] Opérations de débit et de crédit sur un compte.
- [x] Refus d'un débit supérieur au solde.
- [x] Publication d'un événement Kafka après chaque opération.
- [x] Microservice d'analyse avec Kafka Streams.
- [x] Nombre d'opérations et totaux des débits et des crédits, par compte, par jour et par mois.
- [x] Tableau de bord Angular actualisé automatiquement.
- [x] Écran Angular pour consulter et ajouter des opérations.

---

## Architecture

```mermaid
flowchart LR
    A[Application Angular] -->|REST| G[API Gateway]
    G --> E[ebank-service]
    G --> N[analytics-service]
    E --> D[(Base H2)]
    E -->|topic ebank.operations| K[(Apache Kafka)]
    K -->|Kafka Streams| N
```

| Composant | Port | Rôle dans cette partie |
|---|:---:|---|
| Angular | `4200` | Tableau de bord et écran des opérations |
| API Gateway | `9999` | Point d'entrée unique |
| Discovery Service | `8761` | Découverte des microservices |
| Customer-Service | `8086` | Clients propriétaires des comptes |
| EBank-Service | `8087` | Enregistre les opérations et publie les événements |
| Analytics-Service | `8089` | Calcule les statistiques |
| Apache Kafka | `9092` | Transporte les événements |

## Fonctionnement

1. **Enregistrement** — `ebank-service` enregistre l'opération et met à jour le solde dans la même transaction.
   Le compte est verrouillé pendant ce temps : deux opérations simultanées ne faussent pas le solde.
2. **Publication** — L'événement est envoyé dans le topic `ebank.operations`. Si Kafka est arrêté, l'opération
   reste valide et son événement est publié dès que Kafka est de nouveau disponible.
3. **Analyse** — `analytics-service` cumule les opérations par compte, par jour et par mois.
   Un événement reçu deux fois n'est compté qu'une fois.
4. **Affichage** — Le tableau de bord interroge les statistiques toutes les 2 secondes.

Exemple d'événement publié (la clé du message est `accountId`) :

```json
{
  "operationId": 91,
  "accountId": "d0bc1b33-ed03-471e-b2e3-39c18f5d576d",
  "type": "CREDIT",
  "amount": 42.50,
  "balanceAfter": 7292.50,
  "date": "2026-12-31T23:49:58.084459Z"
}
```

---

## API

Les API sont accessibles via la Gateway : `http://localhost:9999`.

| Méthode | URL | Rôle |
|---|---|---|
| `GET` | `/EBANK-SERVICE/accounts/{id}/operations` | Opérations d'un compte |
| `POST` | `/EBANK-SERVICE/accounts/{id}/operations` | Enregistrer une opération |
| `GET` | `/ANALYTICS-SERVICE/stats?period=MONTH&date=2026-12-31` | Statistiques du mois |
| `GET` | `/ANALYTICS-SERVICE/stats?period=DAY&date=2026-12-31` | Statistiques du jour |

Exemple de corps pour enregistrer une opération :

```json
{ "type": "DEBIT", "amount": 150.50, "description": "Paiement par carte" }
```

| Code | Signification |
|:---:|---|
| `201` | Opération enregistrée |
| `400` | Type ou montant invalide |
| `404` | Compte inconnu |
| `409` | Solde insuffisant |
| `503` | Statistiques pas encore disponibles |

---

## Captures d'écran

<p align="center">
  <b>Tableau de bord en temps réel</b><br/>
  <img width="100%" alt="Tableau de bord en temps réel" src="docs/images/tableau-de-bord.jpg" />
</p>

<table>
  <tr>
    <th width="50%">Opérations d'un compte</th>
    <th width="50%">Débit refusé : solde insuffisant</th>
  </tr>
  <tr>
    <td align="center"><img width="100%" alt="Opérations d'un compte" src="docs/images/operations.jpg" /></td>
    <td align="center"><img width="100%" alt="Débit refusé" src="docs/images/debit-refuse.jpg" /></td>
  </tr>
  <tr>
    <th>Liste des comptes</th>
    <th>Services enregistrés dans Eureka</th>
  </tr>
  <tr>
    <td align="center"><img width="100%" alt="Liste des comptes" src="docs/images/comptes.jpg" /></td>
    <td align="center"><img width="100%" alt="Services dans Eureka" src="docs/images/eureka.jpg" /></td>
  </tr>
</table>

---

## Lancement

**Prérequis :** Java 21, Maven, Node.js avec npm, et Docker.

**1. Démarrer Kafka**, depuis la racine du projet :

```bash
docker compose up -d --wait
```

**2. Démarrer les microservices**, dans cet ordre, depuis IntelliJ ou avec `mvn spring-boot:run` dans chaque dossier :

1. `discovery-service`
2. `customer-service`
3. `ebank-service`
4. `analytics-service`
5. `gateway-service`

**3. Démarrer Angular** :

```bash
cd angular-front
npm install
npm start
```

**4. Ouvrir** `http://localhost:4200/dashboard`.

### Données fictives

Au premier démarrage, `ebank-service` crée 15 comptes avec des opérations du jour, d'il y a 30 jours et d'il y a
60 jours. Les données locales sont conservées dans le dossier `.ebank` du répertoire personnel.

Pour repartir de zéro, arrêter les services, exécuter `docker compose down -v` (supprime les données de Kafka) et
supprimer ce dossier `.ebank`. Il faut faire **les deux**, sinon les statistiques ne correspondent plus aux comptes.

---

## Scénarios à tester

1. **Temps réel** — Ouvrir le tableau de bord dans un onglet. Dans un autre, ouvrir **Accounts**, puis
   **Opérations**, et enregistrer un crédit. Le tableau de bord change sans être rechargé.
2. **Débit refusé** — Saisir un débit supérieur au solde : un message s'affiche et le solde ne change pas.
3. **Panne de Kafka** — Exécuter `docker compose stop kafka`, enregistrer une opération, puis
   `docker compose start kafka` : l'opération apparaît ensuite dans les statistiques.

### Tests automatisés

```bash
(cd ebank-service && mvn test)
(cd analytics-service && mvn test)
(cd angular-front && npm test -- --watch=false)
```

---

<a id="partie-2"></a>

# E-Bank — Partie 2 : Demandes de crédit, outils MCP et tableau de bord conseiller

**Réalisé par :** Oussama BOUSTANE

**Branche :** `Oussama_Branch`

## Présentation

Le nouveau microservice `credit-service` gère les demandes de crédit dans sa propre base H2. Un client dépose sa
demande depuis Angular ou depuis le chatbot Telegram, et un conseiller l'accepte ou la refuse en donnant un motif.
Les deux canaux utilisent les mêmes règles de validation et alimentent les mêmes indicateurs.

### Correspondance avec l'énoncé

| Exigence | Réalisation |
|---|---|
| 1.a — Microservice de demandes de crédit | `credit-service`, avec sa propre base H2 |
| 1.b — Dépôt depuis Angular | Écran « Mes crédits » |
| 1.b — Dépôt depuis Telegram via MCP | Outils MCP et code d'association ; la conversation avec le bot relève de la partie 3 |
| 1.f — Tableau de bord conseiller | Écran « Suivi des demandes » |
| 2 — Extension : suivi via Telegram | Outil MCP `getMyCreditRequests` |

## Travail réalisé

- [x] Microservice de crédit avec sa propre base de données, accessible par la Gateway.
- [x] Dépôt depuis Angular en deux étapes : saisie, puis confirmation et affichage de la référence.
- [x] Décision du conseiller avec motif obligatoire ; une demande traitée ne peut plus être modifiée.
- [x] Outils MCP pour associer un compte Telegram, déposer une demande et suivre ses demandes.
- [x] Droits vérifiés côté serveur : un client ne voit que ses propres demandes.
- [x] Tableau de bord : demandes en attente, acceptées et refusées, délai moyen de décision, filtre sur la période de dépôt.

## Architecture

```mermaid
flowchart LR
    A[Application Angular] -->|REST| G[API Gateway]
    G --> C[credit-service]
    T[Client Telegram] --> B[ebank-bot]
    B -->|MCP| C
    C --> D[(Base H2 crédit)]
    C -->|nom du client| S[customer-service]
```

`credit-service` utilise le port `8090`.

### Les deux parcours de dépôt

```mermaid
sequenceDiagram
    actor Client
    participant Angular
    participant Gateway as API Gateway
    participant Bot as ebank-bot
    participant Credit as credit-service

    rect rgba(128, 128, 128, 0.1)
    Note over Client,Credit: Parcours 1 - Angular
    Client->>Angular: Saisit le montant et la durée, puis confirme
    Angular->>Gateway: POST /credit-requests
    Gateway->>Credit: Transmet la demande
    Credit-->>Client: Référence et statut En attente
    end

    rect rgba(128, 128, 128, 0.1)
    Note over Client,Credit: Parcours 2 - Telegram
    Client->>Bot: Indique le montant et la durée
    Bot->>Credit: MCP submitCreditRequest (confirmed=false)
    Credit-->>Client: Récapitulatif, rien n'est enregistré
    Client->>Bot: Confirme
    Bot->>Credit: MCP submitCreditRequest (confirmed=true)
    Credit-->>Client: Référence de la demande
    end
```

## API

Les API sont accessibles via la Gateway : `http://localhost:9999/CREDIT-SERVICE`.

| Méthode | URL | Rôle requis | Action |
|---|---|---|---|
| `POST` | `/credit-requests` | Client | Déposer une demande |
| `GET` | `/credit-requests` | Client ou conseiller | Ses demandes, ou toutes pour un conseiller |
| `GET` | `/credit-requests/{reference}` | Client ou conseiller | Consulter une demande |
| `POST` | `/credit-requests/{reference}/decision` | Conseiller | Accepter ou refuser avec un motif |
| `GET` | `/credit-requests/stats?from=2026-12-01&to=2026-12-31` | Conseiller | Indicateurs du tableau de bord |
| `GET` | `/telegram-link` | Client | État de l'association Telegram |
| `POST` | `/telegram-link` | Client | Créer un code d'association (valable 10 minutes) |

```json
{ "amount": 50000, "durationMonths": 24 }
```

```json
{ "accepted": false, "reason": "Mensualité trop élevée" }
```

Le montant va de 1 000 à 1 000 000 et la durée de 6 à 300 mois.

| Code | Signification |
|:---:|---|
| `201` | Demande enregistrée |
| `400` | Montant, durée ou motif invalide |
| `401` | Utilisateur non identifié |
| `403` | Demande d'un autre client, ou rôle insuffisant |
| `404` | Référence inconnue |
| `409` | Demande déjà traitée |

## Outils MCP

| Outil | Rôle |
|---|---|
| `linkTelegramAccount` | Associe la conversation au client grâce au code affiché dans Angular |
| `submitCreditRequest` | Avec `confirmed=false`, renvoie un récapitulatif sans rien enregistrer. Avec `confirmed=true`, enregistre la demande et renvoie sa référence |
| `getMyCreditRequests` | Liste les demandes du client avec leur statut et le motif |

L'identifiant de la conversation Telegram n'est pas un paramètre des outils : le modèle de langage pourrait
l'inventer. Le code du bot doit le transmettre dans le contexte des outils, sous le nom `telegramChatId` :

```java
chatClient.prompt(prompt)
        .toolContext(Map.of("telegramChatId", String.valueOf(chatId)))
        .call().content();
```

Sans cet identifiant, les outils refusent l'appel.

## Comptes de démonstration et identité provisoire

En attendant Keycloak, l'utilisateur est choisi dans la barre de navigation (Client 1, 2, 3 ou Conseiller) et envoyé dans des en-têtes HTTP.

| Compte de démonstration | Rôle | Droits |
|---|---|---|
| Client 1 (Amine) | Client | Déposer une demande et consulter les siennes |
| Client 2 (Adam) | Client | Déposer une demande et consulter les siennes |
| Client 3 (Ilyass) | Client | Déposer une demande et consulter les siennes |
| Conseiller | Conseiller | Consulter et traiter toutes les demandes, accéder au tableau de bord |

**Ces en-têtes peuvent être falsifiés : ce n'est pas une sécurité.** Pour passer à Keycloak, il faut remplacer :

- `HeaderCurrentUserProvider` dans `credit-service` : lire le rôle et le client dans le jeton JWT ;
- `demo-user-interceptor.ts` et `session.ts` dans Angular : utiliser la session Keycloak ;
- l'accès à `/mcp`, qui doit être réservé au bot.

## Captures d'écran

<table>
  <tr>
    <th width="50%">Confirmation avant le dépôt</th>
    <th width="50%">Espace client après le dépôt</th>
  </tr>
  <tr>
    <td><img width="100%" alt="Confirmation du dépôt" src="docs/images/credit-confirmation.jpg" /></td>
    <td><img width="100%" alt="Espace client" src="docs/images/credit-espace-client.jpg" /></td>
  </tr>
  <tr>
    <th>Code pour associer Telegram</th>
    <th>Décision du conseiller</th>
  </tr>
  <tr>
    <td><img width="100%" alt="Code Telegram" src="docs/images/credit-code-telegram.jpg" /></td>
    <td><img width="100%" alt="Décision du conseiller" src="docs/images/credit-decision.jpg" /></td>
  </tr>
  <tr>
    <th>Demandes des deux canaux</th>
    <th>Tableau de bord filtré sur décembre</th>
  </tr>
  <tr>
    <td><img width="100%" alt="Demandes des deux canaux" src="docs/images/credit-demandes.jpg" /></td>
    <td><img width="100%" alt="Tableau de bord des demandes" src="docs/images/credit-tableau-de-bord.jpg" /></td>
  </tr>
</table>

Sur ces captures, la demande du canal Telegram a été déposée en appelant directement l'outil MCP.

## Lancement

Cette partie n'a pas besoin de Kafka. Démarrer dans cet ordre : `discovery-service`, `customer-service`,
`credit-service`, `gateway-service`, puis Angular. `ebank-bot` doit démarrer après `credit-service`.

- Espace client : `http://localhost:4200/credits`
- Demandes à traiter : `http://localhost:4200/advisor/credits`
- Tableau de bord : `http://localhost:4200/advisor/dashboard`

Au premier démarrage, `credit-service` crée trois demandes fictives. Sa base est dans `~/.ebank/credit-db`.

Si la Gateway répond `500` avec l'erreur `NXDOMAIN`, le nom de la machine n'est pas reconnu sur le réseau. Définir la
variable d'environnement `EUREKA_INSTANCE_HOSTNAME=localhost` avant de démarrer les microservices.

## Scénarios à tester

1. **Dépôt** — En tant que Client 1, saisir un montant et une durée, puis confirmer : la référence s'affiche.
2. **Décision** — En tant que Conseiller, traiter la demande : le statut et le motif apparaissent chez le client, et
   le tableau de bord se met à jour.
3. **Droits** — Avec l'identité du Client 2, demander la référence du Client 1 : l'API répond `403`.

```bash
(cd credit-service && mvn test)
(cd angular-front && npm test -- --watch=false)
```

---

<a id="partie-3"></a>

# E-Bank — Partie 3 : Bot Telegram et relevés mensuels avec Spring Batch

**Réalisé par :** Abdelmoghit EL AZZOUZI

**Branche :** `Abdelmoghit_Branch`

## Présentation

Cette partie connecte le chatbot Telegram `ebank-bot` aux outils MCP de `credit-service` avec une sécurité renforcée côté code, et ajoute le microservice `releves-service` basé sur Spring Batch pour générer, stocker, consulter et télécharger les relevés mensuels au format PDF.

### Correspondance avec l'énoncé

| Exigence | Réalisation |
|---|---|
| A.1 — Propagation `telegramChatId` | `EbankAIAgent.chatForTelegram(...)` transmet `telegramChatId` dans `toolContext` |
| A.2 — Mémoire isolée par conversation | Suppression de `"DEFAULT"` ; identifiant `telegram-<chatId>` (et `discord-<channelId>`) |
| A.3 — Prompt système crédit et suivi | Association par code, saisie montant/durée, récapitulatif, confirmation, référence et suivi |
| A.4 — Vérification dans le code | `CreditConfirmationGuard` + `GuardedSubmitCreditToolCallback` bloquent `confirmed=true` sans récapitulatif préalable |
| A.5 — Gestion des erreurs et non-texte | Réponses françaises claires pour les messages non-texte et en cas d'indisponibilité des services |
| B.1 à B.6 — Relevés mensuels Spring Batch | `releves-service` (port `8091`), contrainte unique `(account_id, statement_month)`, PDF OpenPDF, page Angular « Mes relevés » et contrôle d'accès serveur |

## Travail réalisé

- [x] Mise à niveau de `spring-ai` vers `2.0.3` dans `ebank-bot` (alignée avec `ebank-service` et `credit-service`).
- [x] Propagation de `telegramChatId` via `.toolContext(...)` et isolation complète de la mémoire par conversation.
- [x] Garde-fou côté code (`CreditConfirmationGuard`) imposant l'affichage du récapitulatif lors d'un tour précédent avant d'autoriser `confirmed=true` (anti-court-circuit LLM, correspondance montant/durée, TTL 15 min, anti-rejeu).
- [x] Durcissement de `TelegramBot` : messages non-texte traités proprement, messages longs découpés à 4 096 caractères, indisponibilité de service sans plantage de la boucle.
- [x] Nouvelle API mensuelle dans `ebank-service` : `GET /accounts/monthly-operations?month=AAAA-MM` et `GET /accounts/customer/{customerId}`.
- [x] Nouveau microservice `releves-service` (port `8091`) avec base H2 dédiée (`~/.ebank/releves-db`), Spring Batch 6 (`spring-boot-starter-batch-jdbc`), contrainte unique `(account_id, statement_month)` et écriture idempotente (relancer le même mois ne crée aucun doublon).
- [x] Export PDF bancaire généré côté serveur avec OpenPDF (`2.0.3`).
- [x] Page Angular « Mes relevés » / « Relevés mensuels » (`/statements`) avec génération conseiller, filtre par mois, détail des opérations et téléchargement PDF.
- [x] Contrôle d'accès serveur basé sur `CurrentUserProvider` (même contrat que `credit-service`).

## Architecture

```mermaid
flowchart LR
    T[Client Telegram] --> B[ebank-bot :8088]
    B -->|MCP + telegramChatId| C[credit-service :8090]
    B -->|MCP| E[ebank-service :8087]
    B -->|MCP| S[customer-service :8086]

    A[Application Angular :4200] -->|REST| G[API Gateway :9999]
    G --> R[releves-service :8091]
    R -->|OpenFeign| E
    R -->|OpenFeign| S
    R --> DB[(Base H2 releves-db + tables Spring Batch)]
```

| Composant | Port | Rôle dans cette partie |
|---|:---:|---|
| `ebank-bot` | `8088` | Chatbot Telegram/Web/Discord, mémoire isolée et garde-fou de confirmation |
| `releves-service` | `8091` | Job Spring Batch mensuel, persistance idempotente et export PDF |
| `ebank-service` | `8087` | Fournit les opérations mensuelles groupées par compte |
| `credit-service` | `8090` | Outils MCP de liaison, dépôt et suivi des crédits |
| `customer-service` | `8086` | Fournit le nom du titulaire pour les relevés |
| API Gateway | `9999` | Point d'entrée unique pour Angular (`/RELEVES-SERVICE/...`) |
| Angular | `4200` | Écran « Mes relevés » / « Relevés mensuels » |

### Protocole de confirmation Telegram (côté code)

```mermaid
sequenceDiagram
    actor Client
    participant Bot as TelegramBot / EbankAIAgent
    participant Guard as CreditConfirmationGuard
    participant Credit as credit-service (MCP)

    Client->>Bot: "Je veux un crédit de 50 000 sur 24 mois"
    Bot->>Guard: beginTurn(chatId)
    Bot->>Credit: submitCreditRequest(50000, 24, confirmed=false)
    Credit-->>Bot: "Récapitulatif : ..."
    Bot->>Guard: recordSummaryShown(chatId, 50000, 24, tour N)
    Bot-->>Client: Affiche le récapitulatif et demande confirmation

    Note over Bot,Guard: Un appel confirmed=true dans le même tour N est refusé par le code

    Client->>Bot: "Oui, je confirme"
    Bot->>Guard: beginTurn(chatId) -> tour N+1
    Bot->>Guard: validateConfirmation(chatId, 50000, 24)
    Guard-->>Bot: OK
    Bot->>Credit: submitCreditRequest(50000, 24, confirmed=true)
    Credit-->>Bot: "Demande enregistrée avec la référence CR-..."
    Bot->>Guard: consumeSummary(chatId)
    Bot-->>Client: Retourne la référence CR-...
```

## API `RELEVES-SERVICE`

Les API sont accessibles via la Gateway : `http://localhost:9999/RELEVES-SERVICE`.

| Méthode | URL | Rôle requis | Action |
|---|---|---|---|
| `POST` | `/statements/generate?month=2026-12` | Conseiller | Lance le job Spring Batch pour le mois demandé |
| `GET` | `/statements` (option `?month=2026-12`) | Client ou conseiller | Liste les relevés du client connecté, ou tous pour un conseiller |
| `GET` | `/statements/{id}` | Client (propriétaire) ou conseiller | Détail d'un relevé avec toutes ses opérations |
| `GET` | `/statements/{id}/pdf` | Client (propriétaire) ou conseiller | Télécharge le relevé au format PDF (`application/pdf`) |

Endpoint ajouté dans `ebank-service` :

| Méthode | URL | Rôle |
|---|---|---|
| `GET` | `/accounts/monthly-operations?month=2026-12` | Retourne uniquement les comptes ayant au moins une opération sur le mois UTC demandé, triées chronologiquement |
| `GET` | `/accounts/customer/{customerId}` | Liste les comptes d'un client |

| Code | Signification |
|:---:|---|
| `200` | Opération réussie (ou PDF retourné) |
| `400` | Paramètre `month` absent ou invalide (format attendu : `AAAA-MM`) |
| `401` | Utilisateur non identifié |
| `403` | Action réservée au conseiller ou accès au relevé d'un autre client |
| `404` | Relevé inconnu |
| `503` | Service amont (`ebank-service`) indisponible ou échec du batch |

## Identité provisoire et migration Keycloak (Partie 4)

En attendant Keycloak, `releves-service` réutilise exactement le même contrat provisoire que `credit-service` (`CurrentUserProvider` et `HeaderCurrentUserProvider`). L'intercepteur Angular `demo-user-interceptor.ts` a été étendu pour couvrir `/RELEVES-SERVICE/` en plus de `/CREDIT-SERVICE/`.

Pour passer à Keycloak en partie 4, il suffit de remplacer :

- `HeaderCurrentUserProvider` dans `releves-service` (en plus de `credit-service`) pour lire le rôle et le `customerId` depuis le JWT ;
- `demo-user-interceptor.ts` et `session.ts` dans Angular ;
- la sécurisation des endpoints `/mcp` et `ebank-bot`.

## Captures d'écran

<table>
  <tr>
    <th width="50%">Génération Spring Batch (Conseiller)</th>
    <th width="50%">Espace Client 1 — Mes relevés et détail</th>
  </tr>
  <tr>
    <td><img width="100%" alt="Génération des relevés par le conseiller" src="docs/images/releves-generation-conseiller.jpg" /></td>
    <td><img width="100%" alt="Mes relevés côté client" src="docs/images/releves-mes-releves.jpg" /></td>
  </tr>
  <tr>
    <th>Relevé mensuel exporté en PDF</th>
    <th>Microservices enregistrés dans Eureka</th>
  </tr>
  <tr>
    <td><img width="100%" alt="Relevé PDF" src="docs/images/releves-pdf.jpg" /></td>
    <td><img width="100%" alt="Services dans Eureka" src="docs/images/releves-eureka.jpg" /></td>
  </tr>
</table>

## Lancement

Démarrer les microservices dans l'ordre (avec `EUREKA_INSTANCE_HOSTNAME=localhost` si nécessaire) :

1. `discovery-service` (`8761`)
2. `customer-service` (`8086`)
3. `ebank-service` (`8087`)
4. `credit-service` (`8090`)
5. `releves-service` (`8091`)
6. `gateway-service` (`9999`)
7. `ebank-bot` (`8088`, après `customer-service`, `ebank-service` et `credit-service`)
8. `angular-front` (`4200`)

Variables d'environnement à définir pour `ebank-bot` (jamais commitées dans GitHub) :

- `OPENAI_API_KEY` : clé API OpenAI
- `TELEGRAM_TOKEN` : token fourni par `@BotFather`
- `TELEGRAM_BOT_USERNAME` : nom d'utilisateur du bot Telegram (par défaut `EBankMundiapolisBot`)
- `DISCORD_TOKEN` : token Discord (optionnel si seul Telegram est utilisé)

Écrans :

- Espace client : `http://localhost:4200/statements` (« Mes relevés »)
- Espace conseiller : `http://localhost:4200/statements` (« Relevés mensuels »)

La base de `releves-service` est stockée dans `~/.ebank/releves-db`.

## Scénarios à tester

1. **Génération et idempotence** — En tant que Conseiller, générer `2026-12` : 15 relevés sont créés (`COMPLETED`). Relancer `2026-12` : toujours 15 relevés, aucun doublon.
2. **Exactitude des soldes** — Vérifier que pour chaque relevé : `Solde d'ouverture + Total crédits - Total débits = Solde de clôture`.
3. **Droits serveur** — Client 1 voit uniquement ses 5 comptes ; Client 2 reçoit `403` sur l'ID ou le PDF de Client 1 ; un client reçoit `403` sur `POST /statements/generate`.
4. **PDF** — Cliquer sur « Télécharger PDF » et vérifier l'ouverture du relevé mensuel.
5. **Telegram** — Tester un code d'association, un dépôt interrompu (rien n'est créé), un dépôt confirmé (référence visible dans Angular), deux conversations isolées, un message non-texte et le suivi (« où en est ma demande ? »).

### Tests automatisés

```bash
(cd ebank-service && ./mvnw test)
(cd credit-service && ./mvnw test)
(cd releves-service && ./mvnw test)
(cd ebank-bot && ./mvnw test)
(cd angular-front && npm test -- --watch=false && npm run build)
```
