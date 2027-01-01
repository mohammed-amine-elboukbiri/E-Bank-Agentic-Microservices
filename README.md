# 📊 E-Bank — Partie 1 : Opérations bancaires et analyse en temps réel avec Kafka

![Java](https://img.shields.io/badge/Java-21-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-4.1.1-231F20?logo=apachekafka&logoColor=white)
![Kafka Streams](https://img.shields.io/badge/Kafka_Streams-4.2.2-231F20?logo=apachekafka&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-22.3-DD0031?logo=angular&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-Compose-2496ED?logo=docker&logoColor=white)

**Réalisé par :** Mohammed Amine EL BOUKBIRI

**Branche :** `Amine_Branch`

---

## 📌 Présentation

Cette partie ajoute les opérations de débit et de crédit au projet E-Bank, puis les analyse en temps réel.

Chaque opération enregistrée par `ebank-service` est publiée dans Apache Kafka. Le nouveau microservice
`analytics-service` consomme ces événements avec Kafka Streams et calcule des statistiques par compte et par
période. Un tableau de bord Angular les affiche et s'actualise automatiquement.

## 🎯 Travail réalisé

- [x] Opérations de débit et de crédit sur un compte.
- [x] Refus d'un débit supérieur au solde.
- [x] Publication d'un événement Kafka après chaque opération.
- [x] Microservice d'analyse avec Kafka Streams.
- [x] Nombre d'opérations et totaux des débits et des crédits, par compte, par jour et par mois.
- [x] Tableau de bord Angular actualisé automatiquement.
- [x] Écran Angular pour consulter et ajouter des opérations.

---

## 🏗️ Architecture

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

## ⚙️ Fonctionnement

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

## 🔌 API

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

## 📸 Captures d'écran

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

## 🚀 Lancement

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

## 🧪 Scénarios à tester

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
