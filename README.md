<div align="center">

# E-Bank — Architecture microservices et agent IA bancaire

**[Ouvrir E-Bank sur Azure](https://ms-agent-ia-imane.spaincentral.cloudapp.azure.com/)** · [Démonstration](#démonstration-pour-lenseignant) · [Vérifications en ligne](#vérifications-sur-azure) · [Résultats de la CI](#intégration-continue-et-déploiement)

Application bancaire distribuée avec Spring Cloud, Spring AI, MCP (Model Context Protocol) et Angular.

<br/>

![Java](https://img.shields.io/badge/Java-21-ED8B00?style=flat-square&logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-6DB33F?style=flat-square&logo=springboot&logoColor=white)
![Spring Cloud](https://img.shields.io/badge/Spring%20Cloud-2025.1.3-6DB33F?style=flat-square&logo=spring&logoColor=white)
![Spring AI](https://img.shields.io/badge/Spring%20AI-2.0.1-6DB33F?style=flat-square&logo=spring&logoColor=white)
![Google Gemini](https://img.shields.io/badge/Google%20Gemini-Generative%20AI-4285F4?style=flat-square&logo=google&logoColor=white)
![Angular](https://img.shields.io/badge/Angular-19-DD0031?style=flat-square&logo=angular&logoColor=white)
![OpenAPI](https://img.shields.io/badge/OpenAPI-3.1.0-85EA2D?style=flat-square&logo=openapiinitiative&logoColor=black)
![Keycloak](https://img.shields.io/badge/Keycloak-26.8.1-4D4D4D?style=flat-square&logo=keycloak&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache%20Kafka-3.8.0-231F20?style=flat-square&logo=apachekafka&logoColor=white)

<br/>

**Auteure : Imane Mekkaoui**  
Étudiante en master Systèmes distribués et intelligence artificielle

</div>

---

## Démonstration pour l’enseignant

Ce scénario suit une demande de crédit depuis son dépôt jusqu’à la notification de la décision. Utiliser les accès de démonstration communiqués séparément et des données fictives.

| Étape | Action | Résultat attendu |
|---|---|---|
| 1. Accueil | Ouvrir [l’application publique](https://ms-agent-ia-imane.spaincentral.cloudapp.azure.com/) puis choisir **Se connecter**. | Le formulaire Keycloak **Connexion à votre espace** apparaît en français. |
| 2. Dépôt | Se connecter avec `salma` (`CLIENT`). Dans **Mes crédits**, saisir **25 000 MAD** sur **24 mois**, cocher la confirmation et cliquer sur **Déposer ma demande**. | Une référence apparaît sous **Demande enregistrée**. La noter pour retrouver le bon dossier parmi les demandes en attente. |
| 3. Changement de rôle | Cliquer sur **Déconnexion**, puis se reconnecter avec `nora` (`CONSEILLER`). | **Suivi des crédits** présente les indicateurs et les demandes reçues. |
| 4. Décision | Rechercher la référence notée, choisir **Traiter**, saisir un motif et cliquer sur **Accepter** ou **Refuser**. | Le statut et les compteurs changent. La décision est définitive. |
| 5. Suivi | Se déconnecter, revenir avec `salma` et cliquer sur **Actualiser**. | **Mes demandes** et **Notifications** affichent la même référence, la décision et le motif. Si nécessaire, actualiser après quelques secondes pour laisser le temps au consommateur Kafka de traiter l’événement. |

Les [contrôles publics sur Azure](#vérifications-sur-azure) et les [tests authentifiés en CI](#intégration-continue-et-déploiement) sont détaillés séparément.

## Sommaire

- [Démonstration pour l’enseignant](#démonstration-pour-lenseignant)
- [Trois modes d’exécution](#trois-modes-dexécution) · [Architecture Azure](#architecture-azure) · [Vérifications sur Azure](#vérifications-sur-azure)

1. [Introduction et Contexte](#introduction-et-contexte)
2. [Architecture Globale du Systeme](#architecture-globale-du-systeme)
3. [Description Detaillee des Microservices](#description-detaillee-des-microservices)
   - [Discovery Service (Netflix Eureka)](#1-discovery-service--port-8761)
   - [Gateway Service (Spring Cloud Gateway WebFlux)](#2-gateway-service--port-9999)
   - [Customer Service](#3-customer-service--port-8056)
   - [EBank Service et MCP Server](#4-ebank-service--port-8057)
   - [EBank Bot et Agent IA Multi-Canal](#5-ebank-bot--port-8058)
   - [Frontend Client Angular 19](#6-frontend-client-angular-19--port-4200)
   - [Credit-Service](#7-credit-service--port-8059)
   - [Notification-Service](#8-notification-service--port-8060)
4. [Protocole MCP et Fonctionnement de l'Agent IA](#protocole-mcp-et-fonctionnement-de-lagent-ia)
   - [Crédit par Telegram et suivi des demandes](#crédit-par-telegram-et-suivi-des-demandes)
5. [Galerie des Tests et Captures d'Ecran](#galerie-des-tests-et-captures-decran)
   - [Captures du parcours de crédit](#9-connexion-et-rôles-keycloak)
   - [Résultats historiques du parcours de crédit](#résultats-des-tests-du-parcours-de-crédit)
   - [Dépôt Telegram réel, contrôles HTTP et reprise Kafka](#14-du-dépôt-telegram-réel-à-la-notification)
6. [Specifications de l'API REST](#specifications-de-lapi-rest)
7. [Pre-requis Techniques](#pre-requis-techniques)
8. [Guide d'Installation et Ordonnancement du Deploiement](#guide-dinstallation-et-ordonnancement-du-deploiement)
9. [Configuration des Environnements](#configuration-des-environnements)
   - [Comptes de démonstration](#keycloak-et-comptes-de-démonstration)
   - [Kafka et reprise des notifications](#kafka-et-reprise-des-notifications)
10. [Structure du Projet](#structure-du-projet)
11. [Matrice des Technologies et Dependances](#matrice-des-technologies-et-dependances)
12. [Docker, sécurité MCP et validation du déploiement](#docker-sécurité-mcp-et-validation-du-déploiement)
    - [Résultats locaux](#résultats-locaux) · [Démarrage de la pile](#démarrer-les-huit-applications-conteneurisées) · [Autorisations MCP](#autorisations-mcp)
    - [Reproduire les essais](#reproduire-les-essais) · [Cible Compose avec Caddy](#cible-compose-avec-caddy)
13. [Page d’accueil publique et thème Keycloak E-Bank](#page-daccueil-publique-et-thème-keycloak-e-bank)
14. [Intégration continue et déploiement](#intégration-continue-et-déploiement)

---

## Introduction et Contexte

Le projet **E-Bank** illustre la séparation des responsabilités entre microservices, la résilience des échanges et le contrôle des accès dans une application bancaire distribuée.

La **première partie** associe la gestion des clients et des comptes à un agent conversationnel. Le profil `ai` utilise **Spring AI** et **Google Gemini**. Le protocole **MCP** permet d’appeler les outils métier autorisés. Selon la configuration, trois interfaces donnent accès à l’assistant.

- Une application web en **Angular 19** avec affichage progressif des réponses du flux réactif `/chatStream`.
- Un bot de messagerie mobile **Telegram**.
- Un bot communautaire **Discord**.

La **deuxième partie** ajoute les demandes de crédit aux services existants. Un client peut déposer une demande depuis Angular ou Telegram, puis retrouver la même référence sur les deux canaux. Le conseiller traite les dossiers dans Angular. Le client reçoit la décision dans ses notifications et peut consulter le statut dans Telegram avec `/demandes`.

---

## Trois modes d’exécution

| Mode | Interface et accès HTTP | Services et infrastructure |
|---|---|---|
| [Développement local](#guide-dinstallation-et-ordonnancement-du-deploiement) | Angular sur `localhost:4200`, Keycloak sur `localhost:8080`, Gateway sur `localhost:9999` | Sept JAR lancés avec [run.sh](scripts/run.sh). Compose démarre Kafka et Keycloak. |
| [Pile Docker Compose complète](#démarrer-les-huit-applications-conteneurisées) | Le profil `stack` sert Angular via son conteneur Nginx. Le complément [compose.cloud.yaml](compose.cloud.yaml) ajoute Caddy en frontal HTTPS sur un hôte dédié. | Angular, les sept services, Kafka et Keycloak sont conteneurisés. Le complément ajoute PostgreSQL pour Keycloak. |
| [Déploiement Azure actuel](#architecture-azure) | Nginx sur Ubuntu sert Angular et relaie `/auth` et `/backend` en HTTPS. | Les sept services Java tournent directement sur la VM. Docker Compose héberge Kafka et Keycloak. |

### Architecture Azure

L’application est hébergée avec **Azure for Students** dans la région **Spain Central**. La VM **Ubuntu 24.04** dispose de **2 vCPU**, **4 Go de RAM** et **4 Go de swap**. Nginx assure la terminaison HTTPS avec un certificat **Let's Encrypt** géré par **Certbot**. Caddy appartient uniquement à la variante Compose sur hôte dédié.

| Chemin public | Destination derrière Nginx | Fonction |
|---|---|---|
| `/` | Fichiers statiques Angular | Accueil public et navigation de l’application monopage |
| `/auth` | Keycloak, royaume `ebank` | Connexion OpenID Connect, PKCE S256 et déconnexion |
| `/backend` | Spring Cloud Gateway | Routage des appels REST vers les services métier et contrôle du JWT par les services protégés |

Les sept processus Spring Boot sont `discovery-service`, `gateway-service`, `customer-service`, `ebank-service`, `credit-service`, `notification-service` et `ebank-bot`. Le [module de sécurité partagé](ebank-security/) est intégré aux applications qui l’utilisent. La disponibilité du site dépend de l’état de la VM et des processus. La reprise automatique après redémarrage de la VM n’a pas été vérifiée.

### Vérifications sur Azure

Contrôles réalisés le **26 décembre 2026** depuis Internet, dans un navigateur sans session et par requêtes HTTPS en lecture seule.

| Contrôle | Observation |
|---|---|
| [Accueil public](https://ms-agent-ia-imane.spaincentral.cloudapp.azure.com/) | HTTP 200, certificat Let’s Encrypt valide, page Angular et bouton **Se connecter** visibles. |
| [Découverte OpenID Connect](https://ms-agent-ia-imane.spaincentral.cloudapp.azure.com/auth/realms/ebank/.well-known/openid-configuration) | HTTP 200. L’émetteur annoncé correspond au domaine HTTPS public suivi de `/auth/realms/ebank`. |
| Accès à la connexion | Le bouton ouvre le formulaire français du thème `ebank`. La requête utilise PKCE S256 et indique `/credits` comme destination après connexion. |
| Routes Angular privées | L’accès direct à `/credits`, `/clients`, `/accounts` et `/bot` redirige vers Keycloak avec la route demandée comme destination de retour. |
| API sans jeton | `GET /backend/api/credits`, `GET /backend/api/advisor/credits` et `GET /backend/api/notifications` renvoient chacun HTTP 401. |

Ces observations couvrent l’accès public et les protections avant authentification. Les dépôts, décisions, notifications, appels MCP et essais de panne décrits plus bas ont leurs propres preuves locales ou en CI. Aucun échange avec Gemini, Discord ou Telegram n’est attesté sur Azure. Les contrôles publics ne déterminent pas la révision de chaque JAR déployé.

---

## Architecture Globale du Systeme

Le schéma présente les ports du développement local et les canaux optionnels. Les services s’enregistrent dans Eureka. Angular passe par la Gateway. Pour les lectures bancaires, le bot relaie le JWT du conseiller. Le client MCP de crédit emploie son propre jeton de service.

```mermaid
flowchart TB
    Web["Angular 19 · 4200"] -->|Connexion OIDC et PKCE| KC["Keycloak · 8080"]
    Web -->|REST et jeton OAuth 2.0| GW["Spring Cloud Gateway · 9999"]
    GW -.->|Découverte| Eureka["Eureka · 8761"]
    GW -->|Dépôt et décision| Credit
    GW -->|Notifications| Notifications
    GW -->|Clients| Customer
    GW -->|Comptes| Bank
    GW -->|Chat| Bot
    TG["Telegram privé"] -->|Long polling| Bot["EBank Bot · 8058"]
    Discord["Discord"] --> Bot
    Bot -->|Client Credentials| KC
    Bot -->|Dialogue et confirmation| MCP["Client MCP de crédit"]
    MCP -->|linkTelegram, submitCredit, listCredits| Credit["Credit-Service · 8059"]
    Bot --> AI["Spring AI · Gemini"]
    AI -->|MCP · lecture conseiller| Customer["Customer-Service · 8056"]
    AI -->|MCP · lecture conseiller| Bank["EBank-Service · 8057"]
    Bank -->|OpenFeign et OAuth 2.0| Customer
    Customer --> CustomersDB[("H2 · Clients")]
    Bank --> AccountsDB[("H2 · Comptes")]
    Credit -->|Transaction| CreditDB[("H2 · Crédits, liens et outbox")]
    CreditDB -->|Après commit| Publisher["Publication par Credit-Service"]
    Publisher -->|CREDIT_REQUEST_CREATED| Kafka["Apache Kafka · 9092"]
    Publisher -->|CREDIT_REQUEST_DECIDED| Kafka
    Kafka -->|Consommation des décisions| Notifications["Notification-Service · 8060"]
    Notifications --> Inbox[("H2 · Notifications")]
```

<details>
<summary>Architecture initiale des services clients, comptes et assistant IA</summary>

```
+---------------------------------------------------------------------------------------+
|                                    COUCHE CLIENTS                                     |
|    Navigateur Web (Angular 19)   |   Application Telegram   |   Client Discord        |
+-----------------+----------------+------------+-------------+------------+------------+
                  |                             |                          |
                  | HTTP REST / SSE             | Long Polling             | WebSocket  |
                  v                             v                          v
+-----------------------------------+   +-----------------------------------------------+
|          GATEWAY SERVICE          |   |                                               |
|       Port 9999 (Spring WebFlux)  |   |                                               |
|  - Routage dynamique Eureka       |   |                                               |
|  - CORS Filter Global             |   |                                               |
+-----------------+-----------------+   |                                               |
                  |                     |                   EBANK BOT                   |
                  | Routage dynamique   |              Agent IA Multi-Canal             |
                  v                     |                   Port 8058                   |
+-----------------------------------+   |  - Spring AI + Google Gemini                  |
|         DISCOVERY SERVICE         |<--+  - ChatClient avec Memoire Conversationnelle  |
|         Port 8761 (Eureka)        |   |  - MCP Client (Consommateur d'outils)         |
+---------+-------------------+-----+   |  - Endpoints REST (/chat, /chatStream)        |
          ^                   ^         +-----------------------+-----------------------+
          | Enregistrement    | Enregistrement                  |
          |                   |                                 | Appels d'outils MCP
          |                   |                                 | (Streamable HTTP / SSE)
+---------+---------+   +-----+-------------+                   |
| CUSTOMER SERVICE  |   |   EBANK SERVICE   |<------------------+
|     Port 8056     |   |     Port 8057     |
| - Referentiel JPA |   | - Comptes bancaires
| - Base H2 Memoire |   | - MCP Server (@McpTool)
| - API REST Client |   | - Client Feign (Resilience4j)
+---------^---------+   +-----+-------+-----+
          |                   |       |
          +--- OpenFeign -----+       +---> Base H2 Comptes
               + Circuit Breaker
```

</details>

---

## Description Detaillee des Microservices

### 1. Discovery Service — Port 8761

Le registre central de services assure la decouverte dynamique et l'aiguillage entre tous les microservices de l'ecosysteme sans couplage par adresses IP statiques.

- **Composant** : Netflix Eureka Server
- **Dependance** : `spring-cloud-starter-netflix-eureka-server`
- **Comportement** : Mode serveur autonome (`register-with-eureka: false`, `fetch-registry: false`).
- **Dashboard Eureka** : `http://localhost:8761`

---

### 2. Gateway Service — Port 9999

Point d'entree unifie du systeme base sur une architecture non-bloquante reactive.

- **Composant** : Spring Cloud Gateway Server (WebFlux)
- **Routage Dynamique** : Utilisation de `DiscoveryClientRouteDefinitionLocator` couple a Eureka pour publier automatiquement des routes d'acces du type `http://localhost:9999/{NOM-DU-SERVICE}/**`.
- **Politique CORS** — La Gateway autorise l’origine Angular `http://localhost:4200`. Les routes `/api/credits`, `/api/telegram` et `/api/advisor` desservent Credit-Service. La route `/api/notifications` dessert Notification-Service.

---

### 3. Customer Service — Port 8056

Microservice dedie au cycle de vie des clients bancaires.

- **Composant** : Spring Boot Web MVC + Spring Data JPA
- **Stockage** : Base relationnelle H2 en memoire (`jdbc:h2:mem:customer-db`)
- **Modèle métier** — Entité `Customer` (identifiant, nom et adresse électronique).
- **Serveur MCP** — `getAllCustomers`, `findCustomerById` et `saveCustomer` via Streamable HTTP.
- **Contrat d'API** :
  - `GET /customers` : Liste exhaustive des clients.
  - `GET /customers/{id}` : Consultation d'un client par son identifiant unique.
  - `POST /customers` : Creation d'un nouveau client.

---

### 4. EBank Service — Port 8057

Microservice coeur metier charge des comptes bancaires, de la communication inter-services et de l'exposition des outils pour l'IA.

- **Composant** : Spring Boot Web MVC + Spring Data JPA + Spring AI MCP Server
- **Stockage** : Base relationnelle H2 en memoire (`jdbc:h2:mem:accounts-db`)
- **Console d'administration H2** — Désactivée dans la configuration sécurisée.
- **Documentation OpenAPI / Swagger** : `http://localhost:8057/swagger-ui.html`
- **Communication Inter-Services** :
  - Client declaratif **Spring Cloud OpenFeign** (`CustomerRestClient`) interrogeant le service `CUSTOMER-SERVICE`.
  - Mecanisme de tolerance aux pannes **Resilience4j Circuit Breaker** pour pallier l'indisponibilite eventuelle du service client.
- **Serveur MCP (Model Context Protocol)** :
  - Transport Streamable HTTP sur `/mcp`.
  - Methodes decorees avec `@McpTool` et parametrees avec `@McpToolParam`.

```java
@McpTool(description = "Get all bank accounts")
public List<BankAccount> getAllBankAccounts() { ... }

@McpTool(description = "Get bank account by id")
public BankAccount getBankAccountById(@McpToolParam(description = "bank account id") String id) { ... }

@McpTool(name = "save", description = "Create a bank account with a generated ID and creation date")
public BankAccount createAccount(@McpToolParam(description = "balance, type and customerId") NewAccount bankAccount) { ... }
```

---

### 5. EBank Bot — Port 8058

Agent autonome base sur les LLM (Google Gemini) capable d'interpreter des intentions en langage naturel et d'executer des appels d'outils (Tool Calling) a travers le reseau.

- **Moteur IA** : Spring AI 2.0.1 avec le modele Google Generative AI (Gemini).
- **Gestion de Contexte** : `MessageChatMemoryAdvisor` conservant un fil de memoire par session ou par utilisateur.
- **Client MCP** — Avec le profil `ai`, [AdvisorTools](ebank-bot/src/main/java/org/mekkaoui/imane/ebankbot/agents/AdvisorTools.java) ne fournit au `ChatClient` que les outils de lecture du conseiller authentifié. Le client MCP de crédit reste isolé du modèle.
- **Canaux d'Interaction** :
  - **REST API Synchrone** : `GET /chat?query=...&conversationId=...`
  - **REST API Asynchrone Reactive** : `GET /chatStream?query=...&conversationId=...` retournant un flux `Flux<String>`.
  - **Telegram Bot** : Client `TelegramLongPollingBot` reagissant aux messages textes entrants, affichant un indicateur de saisie ("typing..."), appelant l'agent avec un identifiant de conversation dedie (`telegram-{chatId}`) et restituant la reponse.
  - **Discord Bot** : Listener d'evenements JDA via `@DiscordController` et `@DiscordMapping`, gerant un fil memoire `discord-user-{id}-channel-{id}`.

---

### 6. Frontend Client Angular 19 — Port 4200

Application monopage moderne developpee en Angular 19 (composants autonomes Standalone, RxJS et directives structurelles avancees).

- **Accueil** ([HomeComponent](angular-front/src/app/home/)) — La route publique `/` présente les services et ouvre la connexion Keycloak. [Les gardes Angular](angular-front/src/app/app.routes.ts) protègent les autres routes.
- **Composant Clients** (`ClientsComponent`) : Affichage des clients sous forme de tableau reactif via `AsyncPipe` et gestion des etats de chargement / erreur.
- **Composant Comptes** (`AccountsComponent`) : Consultation des comptes bancaires, type de compte (Courant / Epargne), solde et proprietaire.
- **Composant Assistant IA** (`BotUiComponent`) : Interface conversationnelle supportant les requetes instantanees et le streaming progressif de texte avec rendu Markdown dynamique via `ngx-markdown`.
- **Espace client** (`CreditComponent`) — Saisie du montant et de la durée, confirmation, référence de dépôt, suivi des statuts, association Telegram et notifications personnelles.
- **Espace conseiller** — Les demandes des deux canaux alimentent la liste et les trois compteurs. Le filtre utilise les dates de dépôt inclusives en UTC. Le délai moyen entre dépôt et décision porte uniquement sur les dossiers traités de la période.

---

### 7. Credit-Service — Port 8059

[Credit-Service](credit-service/) applique les mêmes règles aux canaux `ANGULAR` et `TELEGRAM`. Le montant en MAD doit être positif, avec au plus 12 chiffres entiers et deux décimales. La durée va de 1 à 360 mois. Le service attribue une référence unique, enregistre la date de dépôt et place la demande en attente.

| Statut | Opération | Contrôle côté serveur |
|---|---|---|
| `PENDING` | Dépôt confirmé | Identité issue du jeton Keycloak ou de l’association Telegram vérifiée |
| `ACCEPTED` | Accord du conseiller | Date de décision et motif non vide de 500 caractères au maximum |
| `REJECTED` | Refus du conseiller | Mêmes contrôles que pour un accord |

La mise à jour SQL cible uniquement une demande encore en attente. Une seconde décision renvoie HTTP 409. La base H2 sur disque `.local/credit-service.mv.db` contient les demandes, les associations Telegram et les événements à publier.

---

### 8. Notification-Service — Port 8060

[Notification-Service](notification-service/) consomme les décisions de crédit et conserve leur référence, leur date, leur statut et leur motif dans `.local/notification-service.mv.db`. Il filtre la boîte de réception avec le sujet Keycloak du client connecté. La clé primaire `event_id` empêche la création d’un doublon lors d’un rejeu Kafka.

---

## Protocole MCP et Fonctionnement de l'Agent IA

Le **Model Context Protocol (MCP)** standardise la découverte et l’appel des outils métier. Le schéma ci-dessous conserve les exemples et canaux de la première partie. Dans la version sécurisée, la consultation de la liste générale des clients et comptes est réservée au conseiller sur le Web. Les [autorisations MCP](#autorisations-mcp) détaillent les contrôles par canal.

```
[Utilisateur]
      |  1. "Donne-moi la liste des clients" ou "liste des comptes"
      v
[EBank Bot : ChatClient Spring AI]
      |  2. Envoi du prompt systeme, de l'historique et des schemas MCP a Gemini
      v
[Google Gemini]
      |  3. Detection du besoin d'outil : appel de getAllCustomers() ou getAllBankAccounts()
      v
[EBank Bot : MCP Client]
      |  4. Requete RPC HTTP/SSE vers EBank Service
      v
[EBank Service : MCP Server]
      |  5. Execution de BankAccountRepository.findAll() ou Feign Client
      v
[Base de donnees H2]
      |  6. Donnees metiers (Clients: Mohamed, Imane, yassine / Comptes)
      v
[EBank Service --> EBank Bot]
      |  7. Retour JSON structure
      v
[Google Gemini]
      |  8. Synthese finale en langage naturel
      v
[Utilisateur (Web Angular / Telegram / Discord)]
         "Voici la liste des clients :
          1. ID : 1, Nom : Mohamed, Email : Mohamed@gmail.com
          2. ID : 2, Nom : Imane, Email : Imane@gmail.com
          3. ID : 3, Nom : yassine, Email : yassine@gmail.com"
```

### Crédit par Telegram et suivi des demandes

Le client utilise un chat privé. [CreditConversation](ebank-bot/src/main/java/org/mekkaoui/imane/ebankbot/telegram/CreditConversation.java) contrôle la confirmation dans le code du bot. Les [outils MCP de crédit](credit-service/src/main/java/org/mekkaoui/imane/creditservice/TelegramTools.java) fonctionnent sans Gemini.

| Étape | Action du client | Traitement |
|---|---|---|
| Association | Se connecter à Angular, cliquer sur **Générer un code** et envoyer `/lier CODE` au bot | `linkTelegram` lie l’expéditeur du chat au sujet Keycloak. Le code expire en cinq minutes, se consomme une seule fois et seule son empreinte est conservée. |
| Préparation | Envoyer `/credit`, puis le montant et la durée dans deux messages | Le bot récapitule le montant et la durée. Aucune demande n’est enregistrée à ce stade. |
| Dépôt | Envoyer `CONFIRMER` en texte | `submitCredit` résout le client associé et renvoie la référence. L’identifiant du brouillon protège contre un double dépôt. |
| **Extension de suivi** | Envoyer `/demandes` | `listCredits` renvoie les demandes personnelles des deux canaux avec leurs statuts. |

Le brouillon expire après dix minutes. `/annuler`, `/demandes` ou le redémarrage du bot ferment le dialogue en cours. Dans Angular, **Dissocier Telegram** révoque l’association ou le code en attente.

---

## Galerie des Tests et Captures d'Ecran

Les huit premières captures conservent la démonstration initiale sur données fictives. Les suivantes présentent le parcours de crédit sécurisé. Ces campagnes historiques documentent les versions testées à l’époque. Les [contrôles sur Azure](#vérifications-sur-azure) sont consignés séparément.

### 1. Annuaire de Services Eureka (Service Discovery)

Enregistrement dynamique et verification de l'etat operationnel (Status UP) de tous les microservices (`CUSTOMER-SERVICE`, `EBANK-SERVICE`, `GATEWAY-SERVICE`, `EBANK-BOT`) sur le serveur Eureka.

![Eureka Service Discovery Dashboard](screenshots/eureka-dashboard.jpg)

---

### 2. Documentation et Test des Endpoints Swagger OpenAPI

Documentation OpenAPI 3.0 auto-generee pour `ebank-service`, permettant de tester interactivement la manipulation des comptes et l'exposition REST.

![Swagger OpenAPI Documentation](screenshots/swagger-ebank.jpg)

---

### 3. Application Web Angular — Repertoire des Clients

Affichage dynamique de la liste des clients charges depuis le microservice client a travers la passerelle Spring Cloud Gateway avec la session administrateur active d'**Imane Mekkaoui** et les clients du referentiel : Mohamed, Imane Mekkaoui, yassine.

![Angular 19 Clients Page](screenshots/angular-clients.jpg)

---

### 4. Application Web Angular — Repertoire des Comptes Bancaires

Tableau des comptes bancaires affichant les identifiants UUID, soldes fictifs (25 101,67 EUR, 49 968,78 EUR, 49 575,17 EUR), types de comptes et clients associes sous la session admin d'**Imane Mekkaoui**.

![Angular 19 Accounts Page](screenshots/angular-accounts.jpg)

---

### 5. Application Web Angular — Assistant Conversationnel IA

Interface de dialogue avec l'agent IA integre dans le frontend Angular. L'agent repond a la requete "Liste des clients" en extrayant les informations en direct via les outils MCP : Client 1 (Mohamed), Client 2 (Imane Mekkaoui), Client 3 (yassine).

![Angular 19 AI Chat Interface](screenshots/angular-bot.png)

---

### 6. Integration Mobile — Bot Telegram EBank (@EbankBotarm)

Execution en situation reelle du bot Telegram officiel `@EbankBotarm`. A la commande "liste des comptes", l'agent IA invoque les outils MCP de `ebank-service` et formate les comptes avec leurs identifiants UUID, types (`CURRENT-ACCOUNT`, `SAVING-ACCOUNT`), soldes et dates de creation.

![Telegram Bot Mobile Interface](screenshots/telegram-bot.jpg)

---

### 7. Passerelle Spring Cloud Gateway — Endpoint API Comptes Bancaires

Consommation de l'API bancaire a travers la passerelle Spring Cloud Gateway sur le port 9999 (`http://localhost:9999/EBANK-SERVICE/accounts`) montrant le routage dynamique et la reponse JSON.

![Gateway API Accounts Response](screenshots/gateway-api-accounts.jpg)

---

### 8. Reponse Structuree de l'Agent IA — Extraction des Clients

Formatage synthetique par l'Agent IA de la liste des clients retournee par l'appel d'outil MCP (`Mohamed`, `Imane`, `yassine`).

![Bot Clients Response](screenshots/bot-client-response.png)

---

### 9. Connexion et rôles Keycloak

| Connexion au domaine `ebank` depuis Angular | Rôles métier dans la console Keycloak |
|---|---|
| [![Formulaire de connexion Keycloak](screenshots/keycloak-connexion.png)](screenshots/keycloak-connexion.png) | [![Rôles CLIENT et CONSEILLER du domaine ebank](screenshots/keycloak-roles.png)](screenshots/keycloak-roles.png) |

---

### 10. Espace client — Confirmation et dépôt Angular

| Exemple de saisie avant envoi, 12 750 MAD sur 18 mois | Référence du dépôt de démonstration, 25 000 MAD sur 24 mois |
|---|---|
| [![Formulaire de crédit confirmé](screenshots/credit-confirmation-angular.png)](screenshots/credit-confirmation-angular.png) | [![Accusé de dépôt et référence](screenshots/credit-depot.png)](screenshots/credit-depot.png) |

---

### 11. Association de Telegram à E-Bank

| Code temporaire masqué, avec son heure d’expiration | Association existante du compte de Salma |
|---|---|
| ![Génération du code à usage unique](screenshots/credit-code-telegram.png) | ![Association existante détectée par Credit-Service](screenshots/credit-association-telegram.png) |

Le bot de crédit utilisé pour la démonstration est `@ImaneEBankBot`. La sixième capture de la galerie présente le bot de la première partie.

#### Association et récapitulatif dans le chat privé

| 1. Association du compte | 2. Récapitulatif avant dépôt |
|---|---|
| [![Confirmation de l’association après la commande /lier, code masqué](screenshots/telegram-association.png)](screenshots/telegram-association.png) | [![Saisie du montant et de la durée avec la commande /credit](screenshots/telegram-recapitulatif.png)](screenshots/telegram-recapitulatif.png) |
| Le bot confirme l’association à E-Bank après validation du code à usage unique, masqué sur la capture. | Le bot récapitule la demande de **25 000 MAD sur 24 mois** et invite le client à confirmer ou à annuler. |

#### Confirmation du dépôt et suivi des demandes

| 3. Confirmation explicite | 4. Suivi avec `/demandes` |
|---|---|
| [![Enregistrement du crédit après le message CONFIRMER](screenshots/telegram-confirmation.png)](screenshots/telegram-confirmation.png) | [![Liste des demandes personnelles et de leurs statuts dans Telegram](screenshots/telegram-suivi.png)](screenshots/telegram-suivi.png) |
| Après le message `CONFIRMER`, le bot renvoie la référence du dossier et son statut initial `PENDING`. | Le client retrouve la même référence en tête de liste, toujours en attente, ainsi qu’un crédit de **18 500 MAD sur 36 mois** accepté. |

---

### 12. Tableau de bord conseiller — Deux canaux et une seule décision

| Dossiers Angular et Telegram en attente | Filtre par date et motif obligatoire avant décision |
|---|---|
| [![Liste des demandes des deux canaux](screenshots/credit-conseiller.png)](screenshots/credit-conseiller.png) | [![Traitement et choix du conseiller](screenshots/credit-traitement.png)](screenshots/credit-traitement.png) |

Après acceptation de la demande Telegram de 18 500 MAD sur 36 mois, le tableau de bord affiche une demande en attente, une acceptée, aucun refus et un délai moyen de 2 min 40 s.

![Indicateurs après la décision du conseiller](screenshots/credit-decision.png)

---

### 13. Suivi et notification après reprise du consommateur Kafka

| Espace client après le redémarrage du consommateur | Affichage mobile |
|---|---|
| [![Décision et notification correspondante](screenshots/credit-notification.png)](screenshots/credit-notification.png) | [<img src="screenshots/credit-mobile.png" alt="Suivi des deux demandes sur mobile" width="180">](screenshots/credit-mobile.png) |

### Résultats des tests du parcours de crédit

Cette première campagne locale précède l’ajout de l’accueil public. Les totaux de l’époque sont conservés pour interpréter les captures. La [suite Angular actuelle](#intégration-continue-et-déploiement) compte **10/10 tests réussis**.

| Vérification | Résultat observé |
|---|---|
| Maven et Angular | Compilations réussies. 13 tests Java réussis (12 dans les services et 1 à la racine) et 8 tests Angular réussis sous Chrome. Angular signale un dépassement du seuil d’avertissement du paquet initial et quatre sélecteurs CSS ignorés. |
| Deux canaux, même identité | Dépôt Angular de 25 000 MAD sur 24 mois et dépôt Telegram de 18 500 MAD sur 36 mois rattachés au même client. Les deux dossiers apparaissent chez le conseiller. |
| Dialogue et suivi MCP | [TelegramMcpIT](ebank-bot/src/test/java/org/mekkaoui/imane/ebankbot/telegram/TelegramMcpIT.java) a utilisé des messages simulés avec Keycloak et le serveur MCP réels. Annulation sans dépôt, code non réutilisable, référence renvoyée et suivi après décision vérifiés. |
| Telegram réel | Le bot a été enregistré auprès de Telegram. Le parcours en chat privé a été validé manuellement et Angular a confirmé l’association existante. |
| Contrôles d’accès | HTTP 401 sans jeton, 403 pour le tableau de bord et la décision avec un rôle client, 404 pour la demande d’un autre client. |
| Décision définitive | Motif vide refusé, indicateurs mis à jour et deuxième décision bloquée par HTTP 409. |
| Arrêt et reprise | La décision a été prise pendant l’arrêt de Notification-Service. Kafka indiquait un message en attente. Après redémarrage, seule la cliente concernée a reçu une notification. |
| Rejeu Kafka | Après rejeu du même événement, l’offset du groupe a atteint 4 sur 4, avec zéro retard et toujours une seule notification. |

Les captures du dossier de 18 500 MAD proviennent de la démonstration avec messages simulés. Les échanges externes Gemini et Discord n’ont pas été retestés dans cette campagne.

---

### 14. Du dépôt Telegram réel à la notification

Le 19 décembre 2026, lors d’un essai avec les services locaux et le réseau Telegram réel, Salma a confirmé **25 000 MAD sur 24 mois** dans le chat privé Telegram à 13 h 42 UTC. Le bot lui a remis la référence **`46093ba6-2c0b-4036-be7e-bbeba74ae274`**. Nora a repris ce même dossier dans Angular et l’a accepté à 18 h 51 UTC, pendant l’arrêt de Notification-Service.

| 1. Confirmation dans Telegram | 2. Dossier en attente chez Nora | 3. Décision et compteurs actualisés |
|---|---|---|
| [![Référence réelle et statut PENDING](screenshots/telegram-confirmation.png)](screenshots/telegram-confirmation.png) | [![Motif saisi pour la demande Telegram de Salma](screenshots/telegram-reel-conseiller.png)](screenshots/telegram-reel-conseiller.png) | [![La demande est acceptée et le nombre de dossiers en attente passe de deux à un](screenshots/telegram-reel-decision.png)](screenshots/telegram-reel-decision.png) |

Le [récapitulatif Telegram](screenshots/telegram-recapitulatif.png) et la confirmation proviennent du chat réel présenté en section 11. Le dossier de **18 500 MAD** (`eab0a554…`) des sections 12 et 13 provient de messages Telegram simulés. L’autre dépôt de 25 000 MAD (`ec2a96ef…`) vient d’Angular.

#### Contrôles d’accès et décision définitive

Les trois sessions Keycloak ont utilisé la Gateway locale. Les captures HTTP et Kafka mettent en forme les [relevés horodatés de curl, des outils Kafka et de l’API de notifications](screenshots/telegram-reel-releves.txt). Les en-têtes d’authentification sont exclus.

| 403 Forbidden | 404 Not Found | 409 Conflict |
|---|---|---|
| Salma ne peut ni ouvrir le tableau de bord conseiller ni prendre une décision. | Yassine ne peut pas consulter la référence de Salma. | Nora tente de refuser le dossier déjà accepté. Le statut reste `ACCEPTED`. |
| [![Deux réponses 403 pour le rôle CLIENT](screenshots/telegram-reel-http-403.png)](screenshots/telegram-reel-http-403.png) | [![Réponse 404 pour un autre client](screenshots/telegram-reel-http-404.png)](screenshots/telegram-reel-http-404.png) | [![Réponse 409 lors de la seconde décision](screenshots/telegram-reel-http-409.png)](screenshots/telegram-reel-http-409.png) |

#### Reprise Kafka et rejeu sans doublon

Pendant l’arrêt, le groupe `ebank-notifications-v1` avait **un message en attente** (offset 5 sur 6). Après redémarrage, il a atteint 6 sur 6. Le [rejeu de la décision](scripts/replay-decision.sh) a porté l’offset à 7 sur 7, sans retard. Les messages aux offsets 5 et 6 ont la même clé, le même contenu et le même `eventId` (`135e1d35-1352-4a7f-94e4-9f1ea0cd7662`).

| Arrêt et reprise du consommateur | Identifiant rejoué et nombre de notifications |
|---|---|
| [![Le retard Kafka passe de zéro à un puis revient à zéro](screenshots/telegram-reel-kafka-reprise.png)](screenshots/telegram-reel-kafka-reprise.png) | [![Une notification après reprise et toujours une après rejeu](screenshots/telegram-reel-kafka-rejeu.png)](screenshots/telegram-reel-kafka-rejeu.png) |

Après actualisation, Salma voit **une seule notification pour `46093ba6…`**. La seconde ligne concerne le dossier simulé `eab0a554…`. Yassine n’a reçu aucune notification pour la référence de Salma.

[![Espace de Salma après rejeu avec une seule notification pour le dépôt Telegram réel](screenshots/telegram-reel-notification.png)](screenshots/telegram-reel-notification.png)

---

## Specifications de l'API REST

### Requetes directes ou via la Passerelle Gateway (Port 9999)

Les exemples de la première partie conservent leurs données fictives d’origine. Pour les exécuter avec la configuration actuelle, joindre le jeton d’accès Keycloak dans l’en-tête `Authorization` au format Bearer. Les répertoires clients et comptes requièrent le rôle `CONSEILLER`. Le chat requiert une session authentifiée et le profil `ai`.

#### 1. Repertoire Clients

```http
GET http://localhost:9999/CUSTOMER-SERVICE/customers
Accept: application/json
```

Reponse :

```json
[
  {
    "id": 1,
    "name": "Mohamed",
    "email": "Mohamed@gmail.com"
  },
  {
    "id": 2,
    "name": "Imane",
    "email": "Imane@gmail.com"
  },
  {
    "id": 3,
    "name": "yassine",
    "email": "yassine@gmail.com"
  }
]
```

#### 2. Repertoire Comptes Bancaires

```http
GET http://localhost:9999/EBANK-SERVICE/accounts
Accept: application/json
```

Reponse :

```json
[
  {
    "id": "de6e2759-e845-4d28-bc4f-4e3223b73610",
    "createdAt": "2026-10-10T12:29:22.176Z",
    "balance": 25101.67,
    "type": "SAVING-ACCOUNT",
    "customerId": 1,
    "customer": null
  },
  {
    "id": "5d2e56e8-40a6-44e1-9e6c-c92a5923acf5",
    "createdAt": "2026-10-10T12:29:22.427Z",
    "balance": 49968.78,
    "type": "SAVING-ACCOUNT",
    "customerId": 2,
    "customer": null
  },
  {
    "id": "63908b0c-475b-4a0b-8c9e-b35e2452ffc7",
    "createdAt": "2026-10-10T12:29:22.431Z",
    "balance": 49575.17,
    "type": "SAVING-ACCOUNT",
    "customerId": 3,
    "customer": null
  }
]
```

#### 3. Agent IA Conversationnel

```http
GET http://localhost:9999/EBANK-BOT/chat?query=Donne-moi%20la%20liste%20des%20comptes&conversationId=session-01
Accept: text/plain
```

#### 4. Crédits, association Telegram et notifications

| Rôle | Méthode et chemin | Usage |
|---|---|---|
| CLIENT | `POST /api/credits` | `{"amount":25000,"months":24,"confirmed":true}` |
| CLIENT | `GET /api/credits` ou `GET /api/credits/{reference}` | Liste personnelle ou détail, 404 pour une demande étrangère |
| CLIENT | `POST /api/telegram/code` | Code valable cinq minutes, tout nouveau code remplace le précédent |
| CLIENT | `DELETE /api/telegram/link` | Révoquer le lien ou un code en attente |
| CLIENT | `GET /api/notifications` | Décisions personnelles |
| CONSEILLER | `GET /api/advisor/credits?from=2026-01-01&to=2026-12-31` | Liste et indicateurs, dates de dépôt facultatives et inclusives en UTC |
| CONSEILLER | `POST /api/advisor/credits/{reference}/decision` | `{"status":"ACCEPTED","reason":"Dossier complet"}` ou `REJECTED` |

Le serveur déduit le canal et l’identité du client. Le corps du dépôt Angular ne contient que `amount`, `months` et `confirmed`.

---

## Pre-requis Techniques

Avant de proceder au demarrage, verifiez que les elements suivants sont installes sur votre machine :

- **Java Development Kit (JDK)** : Version 21 ou superieure.
- **Apache Maven** : Version 3.9+ (ou utilisation des wrappers `mvnw` fournis dans chaque service).
- **Node.js** — Node 22.13+ avec npm pour Angular et le script de démonstration.
- **Angular CLI** — Version 19 installée localement par `npm ci`.
- **Docker Compose** — Version 2 ou supérieure pour Kafka et Keycloak.
- **Scripts locaux** — Bash, curl et OpenSSL sur macOS ou Linux.
- **Clé d’API Google Gemini** — Requise pour l’assistant généraliste avec le profil `ai`. Le parcours de crédit fonctionne indépendamment de ce profil.
- **Identifiants de messagerie** (optionnels) :
  - Jeton Bot Telegram (delivre par `@BotFather`).
  - Jeton Bot Discord (delivre par le portail Discord Developer).

---

## Guide d'Installation et Ordonnancement du Deploiement

Ce guide concerne le **développement local**. Pour exécuter aussi les applications dans Docker, suivre le [guide de la pile complète](#démarrer-les-huit-applications-conteneurisées). La [démonstration sur Azure](#démonstration-pour-lenseignant) ne nécessite aucune installation.

Depuis la racine du dépôt, initialiser les paramètres locaux, démarrer Keycloak et Kafka, puis compiler les modules avec le wrapper Maven. Le fichier [services.xml](services.xml) regroupe les services et leur module de sécurité partagé.

```bash
test -f .env || ./scripts/init-env.sh
docker compose up -d
./mvnw -f services.xml package
```

Pour le bot réel, compléter les variables Telegram dans `.env` avant de lancer les services. La [configuration des environnements](#configuration-des-environnements) décrit les comptes et les profils disponibles.

**Lancement groupé** — Exécuter la commande suivante, puis passer à l’étape 6 dans un autre terminal. Les journaux restent dans `.local/`. Les services s’enregistrent progressivement dans [Eureka](http://localhost:8761/).

```bash
./scripts/run.sh
```

<details>
<summary>Lancement séparé des services, utile pour arrêter uniquement Notification-Service</summary>

Exécuter les étapes 1 à 5 dans des terminaux distincts depuis la racine, à la place du lancement groupé.

### Etape 1 : Demarrage de l'annuaire de services (Eureka)

```bash
./scripts/run.sh discovery-service
```
*Le tableau de bord est accessible a l'adresse : http://localhost:8761*

### Etape 2 : Demarrage du microservice client

```bash
./scripts/run.sh customer-service
```
*Port d'ecoute : 8056*

### Etape 3 : Demarrage du microservice bancaire et serveur MCP

```bash
./scripts/run.sh ebank-service
```
*Port d'ecoute : 8057 | Swagger UI : http://localhost:8057/swagger-ui.html*

### Etape 4 : Demarrage de la passerelle Gateway

```bash
./scripts/run.sh gateway-service
```
*Port d'ecoute : 9999*

### Etape 5 — Crédit, notifications et agent IA

Lancer chaque commande dans son propre terminal.

```bash
./scripts/run.sh credit-service
./scripts/run.sh notification-service
```

Démarrer ensuite le bot, une fois les serveurs MCP disponibles.

```bash
./scripts/run.sh ebank-bot
```
*Port d'ecoute : 8058*

</details>

### Etape 6 : Demarrage du frontend Angular

```bash
cd angular-front
npm ci
npm start
```
*L'application web est accessible sur : http://localhost:4200*

Utiliser `localhost` pour la redirection OpenID Connect. Ctrl+C arrête les processus lancés dans chaque terminal. `docker compose stop` conserve les volumes Kafka et Keycloak. Pour un redémarrage sans modification du code, relancer Compose, les JAR et Angular.

<details>
<summary>Reproduire les tests et la démonstration de reprise</summary>

```bash
./mvnw test
./mvnw -f services.xml test
(
  cd angular-front
  npm ci
  npm run build
  npm test -- --watch=false --browsers=ChromeHeadless
)
```

Les tests Spring couvrent les contrôles de rôles, le rattachement, l’expiration et le rejeu du code, la validation, les décisions, le filtre, le rollback de l’outbox et le dialogue. Le test de notifications utilise un courtier Kafka embarqué avec arrêt, reprise et rejeu. Les tests Angular utilisent Chrome.

Pour pouvoir arrêter uniquement le consommateur, remplacer `./scripts/run.sh` par les deux commandes suivantes, dans deux terminaux distincts.

```bash
./scripts/run.sh discovery-service gateway-service customer-service ebank-service credit-service ebank-bot
./scripts/run.sh notification-service
```

1. Avec **salma**, confirmer un dépôt Angular de 25 000 MAD sur 24 mois et noter la référence.
2. Associer Telegram. Saisir un premier brouillon et l’annuler avant confirmation. Vérifier que le nombre de demandes reste inchangé. Déposer ensuite 18 500 MAD sur 36 mois et confirmer. Comparer les deux références dans Angular et avec `/demandes`.
3. Avec **yassine** dans un autre navigateur, vérifier l’absence des demandes de Salma. L’accès direct à une de ses références renvoie 404. Les appels client au tableau de bord et à la décision renvoient 403. Une requête anonyme renvoie 401.
4. Avec **nora**, retrouver les deux canaux. Tester le filtre par date et l’interdiction d’un motif vide.
5. Arrêter le terminal de Notification-Service avec Ctrl+C. Accepter la demande Telegram avec motif. Contrôler le statut, les compteurs, le délai moyen et l’impossibilité de modifier la décision.
6. Relancer `./scripts/run.sh notification-service`. Actualiser l’espace de Salma et contrôler sa notification puis `/demandes`. Rejouer la décision avec `./scripts/replay-decision.sh REFERENCE`. Après consommation, vérifier que la notification reste unique.

```bash
docker compose exec kafka /opt/kafka/bin/kafka-consumer-groups.sh --bootstrap-server localhost:9092 --describe --group ebank-notifications-v1
```

### Vérification navigateur facultative

Le script [verify.cjs](scripts/verify.cjs) cible une installation de démonstration initialement vide avec Chrome, Node 22+ et les services locaux lancés. Il écrit des demandes et des captures. Il simule les messages privés dans [TelegramMcpIT](ebank-bot/src/test/java/org/mekkaoui/imane/ebankbot/telegram/TelegramMcpIT.java) et utilise les services locaux avec Keycloak, MCP, les API et Kafka. Il ne contacte pas le réseau Telegram.

```bash
npm install --prefix .local playwright-core
node scripts/verify.cjs create
# Arrêter Notification-Service
node scripts/verify.cjs decide
# Relancer Notification-Service
node scripts/verify.cjs verify
./scripts/replay-decision.sh REFERENCE_TELEGRAM
node scripts/verify.cjs verify
node scripts/verify.cjs unlink
```

</details>

---

## Configuration des Environnements

Le script [run.sh](scripts/run.sh) lit le fichier local `.env`. [`.env.example`](.env.example) indique les noms des variables. Les valeurs réelles restent hors du dépôt. Les propriétés ci-dessous sont réparties entre les fichiers de configuration par défaut et les profils `ai` et `discord`.

```properties
# Port et identification du service
spring.application.name=ebank-bot
server.port=8058

# Configuration du modele LLM Google Gemini
spring.ai.google.genai.api-key=${GEMINI_API_KEY}

# Serveurs MCP des clients, comptes et crédits
ebank.bank-url=${BANK_MCP_URL:http://localhost:8057}
ebank.customer-url=${CUSTOMER_MCP_URL:http://localhost:8056}
ebank.credit-url=${CREDIT_MCP_URL:http://localhost:8059}

# Parametres Telegram Bot (optionnel)
telegram.enabled=${TELEGRAM_ENABLED:false}
telegram.token=${TELEGRAM_TOKEN:}
telegram.username=${TELEGRAM_USERNAME:}

# Parametres Discord Bot (optionnel)
discord.token=${DISCORD_TOKEN}

# Enregistrement Eureka
eureka.client.service-url.defaultZone=http://localhost:8761/eureka/
```

### Keycloak et comptes de démonstration

Le fichier [ebank-realm.json](keycloak/ebank-realm.json) est importé automatiquement par Keycloak 26.8.1 au premier démarrage. Compose injecte les variables lors de l’import. Les mots de passe aléatoires sont dans le fichier local `.env` ignoré par Git. Les noms de variables figurent dans [.env.example](.env.example). Conserver ce fichier local et les volumes ensemble. Un domaine déjà présent conserve ses utilisateurs et ses secrets lors d’un redémarrage.

| Identifiant | Rôle | Variable locale |
|---|---|---|
| `salma` | CLIENT | `SALMA_PASSWORD` |
| `yassine` | CLIENT | `YASSINE_PASSWORD` |
| `nora` | CONSEILLER | `NORA_PASSWORD` |
| `admin` | Administration Keycloak, domaine master | `KC_ADMIN_PASSWORD` |

- [Keycloak](http://localhost:8080/) émet les jetons du domaine `ebank`. Angular utilise le client public `ebank-web`, le flux Authorization Code avec PKCE S256 et des jetons en mémoire. L’intercepteur envoie le jeton à la Gateway uniquement.
- Les services Spring Security valident signature, dates, émetteur `KEYCLOAK_ISSUER` et audience `ebank-api`. Ils distinguent le client OAuth par `azp`. L’identité bancaire du parcours crédit est le `sub` vérifié. Le nom d’utilisateur sert à l’affichage. Aucun identifiant de client ni canal n’est accepté dans le formulaire.
- Les clients confidentiels `ebank-bot` et `ebank-service` utilisent le flux Client Credentials avec `BOT_CLIENT_SECRET` et `BANK_CLIENT_SECRET`. Le premier accède aux seuls outils MCP de crédit avec `MCP_CREDIT`. Le second lit un client via Feign. Les jetons techniques ne donnent aucun rôle de conseiller.
- Cette configuration vise un poste de développement de confiance. Keycloak utilise le mode développement. Kafka est en clair sur la boucle locale avec un seul courtier. Utiliser exclusivement des données de démonstration.

### Paramètres Telegram et profils de l’assistant

| Intégration | Variables à renseigner dans `.env` |
|---|---|
| Telegram seul | Mettre `TELEGRAM_ENABLED=true` et conserver `SPRING_PROFILES_ACTIVE=default`. Dans `TELEGRAM_TOKEN`, saisir le jeton du bot obtenu auprès de [BotFather](https://core.telegram.org/bots/tutorial#obtain-your-bot-token). Dans `TELEGRAM_USERNAME`, saisir le nom d’utilisateur du bot sans `@`. |
| Gemini | Mettre `SPRING_PROFILES_ACTIVE=ai` et renseigner `GEMINI_API_KEY` avec la clé du projet [Google AI Studio](https://aistudio.google.com/apikey). Si besoin, ajouter `GEMINI_MODEL` avec un modèle accessible à ce projet. |
| Discord avec Gemini | Conserver la clé Gemini, mettre `SPRING_PROFILES_ACTIVE=ai,discord` et renseigner `DISCORD_TOKEN` avec le jeton de la [page Bot de l’application](https://docs.discord.com/developers/quick-start/getting-started). Activer [Message Content Intent](https://docs.discord.com/developers/events/gateway#privileged-intents) et donner au bot accès en lecture et en écriture à un salon de test privé. |

Une seule instance du bot doit écouter les messages Telegram. Après une modification du fichier `.env`, redémarrer le processus `ebank-bot`.

### Kafka et reprise des notifications

Le sujet `ebank.credit.v1` de Kafka 3.8 en mode KRaft utilise une partition locale. `KAFKA_BOOTSTRAP_SERVERS` vaut `localhost:9092` par défaut. La clé du message est la référence. La demande et la ligne d’outbox sont écrites dans la même transaction. La boucle de publication lit les lignes validées, envoie `CREDIT_REQUEST_CREATED` ou `CREDIT_REQUEST_DECIDED` puis supprime la ligne après acquittement. En cas de panne, la ligne est réessayée avec le même `eventId`.

Kafka assure une livraison au moins une fois. Le producteur est idempotent. Notification-Service ignore les créations, enregistre les décisions avec `event_id` comme clé primaire et valide l’offset après traitement. Le groupe stable `ebank-notifications-v1` reprend à l’offset enregistré, ou au début des messages disponibles lors du premier lancement. La rétention Kafka limite la durée de reprise possible.

### Table de Correspondance des Ports

Ces ports s’appliquent au développement local. Sur Azure, le navigateur utilise le domaine HTTPS et les chemins relayés par Nginx.

| Composant | Port Reseau | Role et Protocole |
|---|---|---|
| **Discovery Service** | 8761 | Eureka Server HTTP / Tableau de bord |
| **Gateway Service** | 9999 | Point d'entree HTTP WebFlux / Reverse Proxy |
| **Customer Service** | 8056 | REST, JPA et serveur MCP Streamable HTTP pour les clients |
| **EBank Service** | 8057 | REST, JPA et serveur MCP Streamable HTTP pour les comptes |
| **EBank Bot** | 8058 | Agent IA (Spring AI, Gemini, Telegram, Discord) |
| **Angular Front** | 4200 | Application Web Monopage (SPA) |
| **Credit-Service** | 8059 | API de crédit, association Telegram et serveur MCP |
| **Notification-Service** | 8060 | API des notifications et consommateur Kafka |
| **Keycloak** | 8080 | OpenID Connect et OAuth 2.0 |
| **Apache Kafka** | 9092 | Événements de création et de décision |

---

## Structure du Projet

Arborescence abrégée de la branche. Chaque application Spring Boot possède un `Dockerfile` et un `.dockerignore` à la racine de son module.

```
ms-agent-ia/
|
|-- .github/workflows/ebank.yml   (CI et déploiement conditionnel sur cible Compose)
|-- discovery-service/
|   |-- src/main/java/org/mekkaoui/imane/discoveryservice/
|   `-- src/main/resources/application.properties
|
|-- gateway-service/
|   |-- src/main/java/org/mekkaoui/imane/gatewayservice/
|   |-- src/main/resources/application.yml  (routes et CORS)
|   `-- src/main/resources/application.properties
|
|-- customer-service/
|   |-- src/main/java/org/mekkaoui/imane/customerservice/
|   |   |-- controllers/       (CustomerRestController)
|   |   |-- entities/          (Customer)
|   |   |-- reposistory/       (CustomerRepository)
|   |   `-- service/           (CustomerService)
|   `-- src/main/resources/application.properties
|
|-- ebank-service/
|   |-- src/main/java/org/mekkaoui/imane/ebankservice/
|   |   |-- controllers/       (EbankRestController)
|   |   |-- entities/          (BankAccount)
|   |   |-- feign/             (CustomerRestClient + Fallback)
|   |   |-- model/             (DTO Customer)
|   |   |-- repository/        (BankAccountRepository)
|   |   `-- services/          (EbankService decore avec @McpTool)
|   `-- src/main/resources/application.properties
|
|-- ebank-bot/
|   |-- src/main/java/org/mekkaoui/imane/ebankbot/
|   |   |-- agents/            (EbankAIAgent et AdvisorTools)
|   |   |-- controllers/       (EbankChatBotController synchrone et reactif)
|   |   |-- discord/           (DiscordBot avec annotations DiscordMapping)
|   |   `-- telegram/          (TelegramBot, CreditConversation, CreditMcpClient)
|   |-- src/main/resources/application-ai.properties
|   |-- src/main/resources/application-discord.properties
|   `-- src/main/resources/application.properties
|
|-- credit-service/           (API, outils MCP, base H2 et publication Kafka)
|-- notification-service/     (Consommateur Kafka et notifications personnelles)
|-- ebank-security/           (JWT, rôles et jetons de service)
|-- keycloak/
|   |-- ebank-realm.json      (clients OAuth, rôles et thème du royaume)
|   `-- themes/ebank/login/
|       |-- theme.properties
|       |-- messages/messages_fr.properties
|       |-- resources/css/ebank.css
|       `-- resources/img/    (logo, fond et favicon)
|-- compose.yaml              (Kafka, Keycloak et profil stack)
|-- compose.cloud.yaml        (complément Caddy et PostgreSQL)
|-- deploy/Caddyfile          (HTTPS de la variante Compose)
|-- postman/ebank.postman_collection.json
|-- services.xml              (Modules Maven)
|-- scripts/
|   |-- init-env.sh, run.sh, wait-stack.sh
|   |-- browser-login.cjs     (connexion et déconnexion Playwright)
|   |-- check-api.cjs, verify.cjs, replay-decision.sh
|   `-- deploy.sh, check-public.sh  (cible Compose dédiée)
|
|-- angular-front/
|   |-- Dockerfile, nginx.conf
|   |-- src/app/
|   |   |-- app.component.ts, app.component.html, app.component.css
|   |   |-- app.config.ts, app.routes.ts
|   |   |-- home/             (home.component.ts, .html, .css et .spec.ts)
|   |   |-- accounts/          (Consultation et gestion des comptes)
|   |   |-- clients/           (Consultation et gestion des clients)
|   |   |-- bot-ui/            (Chatbot conversationnel temps reel)
|   |   |-- credit/            (Espace client et tableau de bord conseiller)
|   |   |-- services/session.service.ts  (Keycloak, PKCE, JWT et chemins HTTP)
|   |   |-- interceptors/      (état de chargement)
|   |   `-- model/             (Modeles TypeScript)
|   `-- angular.json
|
`-- screenshots/
    |-- eureka-dashboard.jpg
    |-- swagger-ebank.jpg
    |-- angular-clients.jpg
    |-- angular-accounts.jpg
    |-- angular-bot.png
    |-- telegram-bot.jpg
    |-- gateway-api-accounts.jpg
    |-- bot-client-response.png
    |-- keycloak-*.png
    |-- credit-*.png
    |-- accueil-public*.png, telegram-*.png
    |-- docker-https-*.png, swagger-*-docker.png, newman-rest-docker.png
    `-- validation-docker.txt, telegram-reel-releves.txt
```

---

## Matrice des Technologies et Dependances

Les versions ci-dessous décrivent les dépendances du dépôt et les outils de validation. La colonne de droite précise le périmètre des composants propres à chaque environnement.

| Domaine | Technologie retenue | Version | Role architectural |
|---|---|---|---|
| **Langage Backend** | Java OpenJDK | 21 | Executable source performant et moderne |
| **Framework Base** | Spring Boot | 4.1.1 | Socle applicatif et conteneur d'injection |
| **Framework Cloud** | Spring Cloud | 2025.1.3 | Orchestration et composants distribues |
| **Service Registry** | Netflix Eureka | Integre Spring Cloud | Annuaire de nommage et decouverte |
| **Passerelle API** | Spring Cloud Gateway | Integre WebFlux | Routage non-bloquant et filtrage |
| **Intelligence Artificielle** | Spring AI | 2.0.1 | Abstraction LLM et Tool Calling |
| **Modele Generatif** | Google Gemini | Google GenAI API | Comprehension et synthese en langage naturel |
| **Protocole Outils IA** | Spring AI MCP Server / Client | 2.0.1 | Standardisation des outils conversationnels |
| **Clients Declaratifs** | Spring Cloud OpenFeign | Integre | Appels HTTP inter-services transparents |
| **Tolerance aux Pannes** | Resilience4j Circuit Breaker | Integre | Isolation des pannes en cascade |
| **Persistance des Donnees** | Spring Data JPA / Hibernate | Integre | Mapping objet-relationnel |
| **Base de données embarquée** | H2 Database Engine | Runtime | En développement, clients et comptes en mémoire, crédits et notifications sur disque. Quatre volumes H2 avec le profil `stack`. |
| **Accès aux données de crédit** | Spring JDBC | Intégré | Écritures transactionnelles et outbox |
| **Authentification** | Keycloak et Spring Security | 26.8.1 / Spring Boot | OpenID Connect, jetons OAuth 2.0 et rôles |
| **Événements** | Apache Kafka et Spring Kafka | 3.8.0 / Spring Boot | Publication et consommation idempotente des décisions |
| **Documentation API** | SpringDoc OpenAPI UI | 3.1.0 | Specification Swagger et tests interactifs |
| **Client Telegram** | TelegramBots Spring Boot Starter | 6.9.7.1 | Interface conversationnelle Telegram |
| **Client Discord** | Spring Boot Starter Discord (JDA) | 4.0.1 | Interface conversationnelle Discord |
| **Frontend Framework** | Angular | 19.x | Application client Single Page (SPA) |
| **Programmation Reactive** | RxJS / Project Reactor | Integre | Flux asynchrones d'evenements et streaming |
| **Accueil et session** | Angular, Keycloak JS | 19.x / 26.x | Accueil public, gardes de routes et flux Authorization Code avec PKCE S256 |
| **Thème de connexion** | `ebank`, parent `keycloak.v2` | Keycloak 26.8.1 | Formulaire natif, styles E-Bank et messages en français |
| **Hébergement Azure** | Azure for Students, Ubuntu | 24.04 | VM de démonstration dans la région Spain Central |
| **Accès HTTPS Azure** | Nginx, Let’s Encrypt, Certbot | VM Ubuntu | Fichiers Angular et reverse proxy vers Keycloak et la Gateway |
| **Conteneurisation** | Docker et Docker Compose | Compose v2+ | Kafka et Keycloak sur Azure, huit images applicatives supplémentaires avec `stack` |
| **Variante Compose dédiée** | Caddy et PostgreSQL | 2 / 17 | HTTPS et persistance Keycloak du complément `compose.cloud.yaml` |
| **Tests fonctionnels** | Playwright Core et Newman | 1.66.1 / 6.2.3 | Navigation Chrome, authentification et exécution de la collection Postman |
| **Intégration continue** | GitHub Actions | Java 21, Node.js 22 | [Workflow E-Bank](.github/workflows/ebank.yml) sur un runner Ubuntu |

---

## Docker, sécurité MCP et validation du déploiement

### Résultats locaux

La campagne Docker du **26 décembre 2026** a utilisé des volumes isolés et, pour les essais HTTPS, un certificat de test Caddy sur la boucle locale. Les captures de cette section proviennent de cette campagne, antérieure au nouvel accueil. Les [vérifications Azure](#vérifications-sur-azure) et les [résultats GitHub Actions](#intégration-continue-et-déploiement) ont été obtenus séparément.

| Parcours | Résultat |
|---|---|
| Maven et Angular | 13 tests Maven et 8 tests Angular réussis lors de cette campagne. Les essais MCP sur serveurs démarrés sont comptés séparément. La suite Angular étendue est passée à **10/10** en CI. |
| REST et Swagger UI | 11 requêtes REST, 17 assertions réussies avec Newman. Les deux répertoires ont répondu 200 dans Swagger UI après authentification. |
| MCP Client Java | Initialisation et liste des outils sur les deux serveurs. Les six outils ont été appelés. Après création, la relecture du compte a retrouvé le nouveau client. Neuf contrôles négatifs sur trois serveurs ont renvoyé 401 ou 403. |
| Persistance | Après recréation des conteneurs Customer-Service et EBank-Service, les quatre clients et les quatre comptes étaient présents. Le compte créé par MCP restait associé au nouveau client. |
| Resilience4J | Deux HTTP 503 simulés ont ouvert le circuit dans le test Feign. L’appel suivant n’a pas atteint le serveur. Une sonde réussie a refermé le circuit. Lors d’un second essai, l’arrêt du conteneur Customer-Service a donné le repli `default/noEmail` en HTTP 200 puis les vraies données après reprise. |
| HTTPS et Keycloak | Connexions PKCE de Salma, Yassine et Nora. Dépôt Angular, isolation du second client, décision du conseiller et rejet d’une seconde décision. Les routes publiques testées pour l’administration, Eureka, Actuator et MCP ont répondu 404. |
| Kafka | Consommateur arrêté pendant la décision, décalage de 2 sur 3 et retard de 1. Après reprise, décalage de 3 sur 3 et retard nul. Une seule notification chez Salma, aucune chez Yassine. |
| Telegram | Appel réel `getMe` en HTTP 200 avec identité vérifiée. Les messages de ce nouvel essai de crédit sont simulés dans `TelegramMcpIT` avec de vrais appels MCP et Kafka. Les captures Telegram antérieures restent dans la galerie. |
| Gemini, chatbot et Discord | Clé Gemini et jeton Discord absents. Avec le profil par défaut, les requêtes authentifiées `/chat` et `/chatStream` ont renvoyé 404. Aucun échange Gemini ou Discord validé pendant cette campagne. |
| Workflow | Analyse statique réussie avec `actionlint`. Les deux [exécutions GitHub Actions](#intégration-continue-et-déploiement) ont ensuite validé le commit `d50a8cc`. |

[Extraits des sorties de tests sans jeton](screenshots/validation-docker.txt) · [Collection Postman](postman/ebank.postman_collection.json) · [Test de panne](ebank-service/src/test/java/org/mekkaoui/imane/ebankservice/CustomerCircuitBreakerTests.java) · [Client de test MCP](ebank-bot/src/test/java/org/mekkaoui/imane/ebankbot/agents/BankMcpIT.java)

<details>
<summary>Rapport Postman exécuté par Newman et réponses Swagger UI</summary>

Le rapport couvre le dossier REST. Les captures Swagger montrent uniquement les réponses afin de garder le jeton Bearer hors des images.

![Résultats du dossier REST de la collection Postman](screenshots/newman-rest-docker.png)
![Swagger UI, GET /customers](screenshots/swagger-customers-docker.png)
![Swagger UI, GET /accounts](screenshots/swagger-accounts-docker.png)
</details>

<details>
<summary>Décision et notification après reprise Kafka en HTTPS local</summary>

La même référence de démonstration figure dans les deux espaces. Le libellé Telegram correspond ici au scénario simulé par le client MCP.

![Décision de Nora sous Docker](screenshots/docker-https-decision.png)
![Notification privée de Salma après reprise du consommateur](screenshots/docker-https-notification.png)
<img src="screenshots/docker-https-mobile.png" alt="Vérification sous Chrome au format mobile" width="320">
</details>

### Démarrer les huit applications conteneurisées

Le profil `stack` de [Compose](compose.yaml) ajoute les sept services de [services.xml](services.xml) et Angular aux conteneurs Kafka et Keycloak du guide initial. `ebank-security` est une bibliothèque. Le projet Maven racine ne fournit pas de service réseau. Les images Java utilisent les JAR compilés avec Java 21 et tournent sans privilèges root. Le Dockerfile Angular compile l’application et sert les fichiers avec Nginx.

Depuis la racine, avec Java 21+, Docker Compose v2 récent et OpenSSL, arrêter d’abord les éventuels processus locaux utilisant les mêmes ports. Pour une base isolée, définir un nom de projet distinct avant de démarrer.

```bash
export COMPOSE_PROJECT_NAME=ebank-demo
test -f .env || ./scripts/init-env.sh
./mvnw -B -ntp -f services.xml clean verify
docker compose --profile stack config --quiet
docker compose --profile stack up -d --build --wait --wait-timeout 480
./scripts/wait-stack.sh
docker compose --profile stack ps
```

Ouvrir [Angular](http://localhost:4200) avec `salma` ou `yassine` pour le parcours client, et `nora` pour le conseiller. Les mots de passe sont dans le fichier local protégé. Kafka annonce `kafka:29092` aux conteneurs et `localhost:9092` aux outils locaux. Le navigateur utilise l’émetteur Keycloak public, tandis que les serveurs récupèrent les clés et les jetons techniques sur le réseau interne.

`docker compose --profile stack stop` conserve les volumes des quatre bases H2, de Kafka et de Keycloak. Les clients et comptes initiaux sont créés uniquement lorsque leur table est vide. Avec le complément `compose.cloud.yaml`, PostgreSQL conserve les données de Keycloak. Cette configuration de démonstration utilise une seule instance de chaque service. Sauvegarder les volumes et le fichier de configuration avant une migration.

### Autorisations MCP

Les règles suivantes mettent à jour les descriptions historiques de l’assistant. Le transport est HTTP Streamable sur `/mcp`. La vérification porte sur le JWT, son émetteur, l’audience `ebank-api`, le client OAuth et les rôles.

| Identité | Customer-Service et EBank-Service | Credit-Service |
|---|---|---|
| Sans jeton valide | 401 | 401 |
| `ebank-web` avec `CLIENT` | 403 | 403 |
| `ebank-web` avec `CONSEILLER` | Lecture et création par client MCP direct | 403 |
| `ebank-bot` avec `MCP_CREDIT` | 403 | Association, dépôt confirmé et suivi Telegram |
| `ebank-service` | Lecture REST d’un client par Feign, aucun accès MCP | 403 |

Le chatbot web ouvre des sessions MCP avec le JWT du conseiller pour la durée de la requête. Seuls `getAllCustomers`, `findCustomerById`, `getAllBankAccounts` et `getBankAccountById` sont présentés au modèle. Le client MCP direct peut aussi appeler `saveCustomer` et `save` avec le rôle conseiller. Les conversations générales des clients, de Telegram et de Discord ne reçoivent aucun de ces outils. Le canal privé de crédit reste séparé.

**Royaume déjà importé.** Keycloak conserve un royaume existant au redémarrage. Pour préserver les utilisateurs, créer le rôle de royaume `MCP_CREDIT` et l’attribuer au compte de service du client `ebank-bot` dans *Clients → ebank-bot → Service account roles*. Renouveler ensuite son jeton. Sur une base neuve, [le fichier d’import](keycloak/ebank-realm.json) effectue cette attribution. Conserver les secrets correspondant au royaume existant.

### Reproduire les essais

Les scripts utilisent Chrome et Node 22.13+ et lisent `.env` ou le fichier désigné par `EBANK_ENV`. Ils récupèrent les jetons au cours de la connexion PKCE, en mémoire. Le mode `capture` remplace les captures de validation correspondantes. Le rapport HTML reste dans `.local`.

```bash
npm install --prefix .local --no-audit --no-fund playwright-core@1.66.1 newman@6.2.3 newman-reporter-htmlextra@1.23.1
node scripts/check-api.cjs rest swagger mcp
node scripts/check-api.cjs rest swagger capture
```

Pour les essais manuels, importer la collection v2.1 dans Postman et lancer le dossier REST dans l’ordre. Utiliser les variables locales `baseUrl`, `clientToken` et `advisorToken` avec les jetons d’accès sans préfixe. Dans [Swagger Customer](http://localhost:8056/swagger-ui/index.html) et [Swagger EBank](http://localhost:8057/swagger-ui/index.html), utiliser *Authorize* avec le jeton du conseiller, puis *Try it out* et *Execute*. Ne pas synchroniser les valeurs ni capturer le bloc curl authentifié.

Le scénario suivant écrit dans une **base de démonstration initialement vide**. Terminer le parcours de crédit avant de tester les créations MCP, car le scénario vérifie les trois clients et les trois comptes initiaux. Le dossier de sortie distinct préserve la galerie existante.

```bash
export EBANK_CAPTURES=.local/recette
node scripts/verify.cjs create
docker compose --profile stack stop notification-service
node scripts/verify.cjs decide
docker compose --profile stack start notification-service
node scripts/verify.cjs verify
node scripts/verify.cjs unlink
MCP_WRITE_TEST=true node scripts/check-api.cjs mcp
```

Pour vérifier le repli sur une installation de test, arrêter `customer-service`, exécuter `node scripts/check-api.cjs fallback`, redémarrer le service puis relancer `./scripts/wait-stack.sh` et `node scripts/check-api.cjs rest`. Le test Maven `CustomerCircuitBreakerTests` observe séparément les transitions internes du circuit avec des seuils propres au test.

Les dossiers facultatifs de la collection permettent de distinguer les accès aux fournisseurs et la génération effective. Renseigner les variables locales décrites dans le guide initial, choisir un modèle disponible et activer `ai,discord` pour les deux canaux. Garder une seule instance de polling Telegram. Vérifier les quotas du projet avant tout appel facturable.

```bash
node scripts/check-api.cjs google discord
docker compose --profile stack up -d --wait ebank-bot
node scripts/check-api.cjs ai
```

Le contrôle Google lit [les métadonnées du modèle](https://ai.google.dev/api/models) et celui de Discord vérifie [l’identité du bot](https://docs.discord.com/developers/resources/user#get-current-user). Le dossier Gemini exige du texte sur les deux routes du chatbot. Pour valider les échanges réels, envoyer depuis un compte humain un message dans le salon Discord privé autorisé, puis effectuer le parcours Telegram privé du guide et comparer la référence avec Angular. Éviter toute donnée bancaire réelle.

### Cible Compose avec Caddy

Cette variante est prévue pour une **machine dédiée à la pile conteneurisée**. La piste [Oracle Cloud Always Free Ampere A1](https://docs.oracle.com/en-us/iaas/Content/FreeTier/freetier_topic-Always_Free_Resources.htm) a été étudiée lors de la préparation du projet. L’instance publique présentée à l’enseignant utilise [Azure avec Nginx](#architecture-azure).

> **Compatibilité des chemins.** Le [Caddyfile](deploy/Caddyfile) et [check-public.sh](scripts/check-public.sh) utilisent `/realms/ebank` à la racine. Le [client Angular actuel](angular-front/src/app/services/session.service.ts) et [Playwright](scripts/browser-login.cjs) attendent `/auth/realms/ebank` hors de `localhost:4200`. Avant toute nouvelle publication sur une cible Caddy, aligner le chemin Keycloak, l’émetteur JWT, les ressources du thème et les contrôles HTTPS. Les essais historiques sous Caddy ne couvrent pas cette nouvelle configuration Angular.

<details>
<summary>Procédure de référence pour une machine Compose distincte</summary>

1. Préparer Java 21 pour la compilation manuelle, Docker Compose v2, Python 3, curl et un utilisateur autorisé à utiliser Docker. Configurer le DNS, ouvrir TCP 80 et 443 pour Caddy et limiter les accès SSH. Les autres ports publiés par Compose écoutent sur la boucle locale.
2. Sur cet hôte, dans une copie neuve du projet, exécuter `./scripts/init-env.sh` une seule fois. Renseigner `DOMAIN` avec le nom DNS seul et vérifier `KC_DB_PASSWORD` ainsi que les variables des canaux utilisés. Conserver le fichier en mode 600 dans `~/ebank/.env`, hors des répertoires de livraison.
3. Après vérification des chemins, compiler avec `./mvnw -B -ntp -f services.xml clean verify`. Le lancement manuel utilise `EBANK_ENV="$HOME/ebank/.env" ./scripts/deploy.sh`. Ce script combine [Compose](compose.yaml) et son [complément HTTPS](compose.cloud.yaml) avec le profil `stack`. Pour un royaume existant, vérifier aussi les URI de redirection et les origines autorisées de `ebank-web`.
4. Pour automatiser cette variante, définir `DEPLOY_HOST`, `DEPLOY_USER` et `PUBLIC_ORIGIN` dans l’environnement GitHub protégé `compose-production`. Les secrets d’environnement `DEPLOY_SSH_KEY` et `DEPLOY_KNOWN_HOSTS` correspondent à la clé dédiée et à la clé hôte vérifiée indépendamment. Les identifiants applicatifs restent sur la machine cible. Les conditions de déclenchement sont décrites dans la [section CI/CD](#intégration-continue-et-déploiement).
5. Le workflow transfère les JAR validés, les fichiers nécessaires à l’interface, le thème et la configuration dans `~/ebank/releases/<sha>`. Il lance les contrôles publics depuis la cible puis depuis le runner. Ces contrôles portent sur TLS, Angular, la découverte OpenID, les requêtes anonymes et le filtrage des routes internes.
6. Sur cette cible distincte, après alignement des chemins, vérifier depuis une autre connexion avec `./scripts/check-public.sh "$PUBLIC_ORIGIN"`, puis `PUBLIC_ORIGIN="$PUBLIC_ORIGIN" node scripts/check-api.cjs rest` avec les comptes de démonstration. Le mode `ai` requiert le profil correspondant. Pour accéder aux ports privés des services de test, utiliser un tunnel SSH local vers les ports 8056, 8057, 8059 et 8080. Réserver les tests d’écriture et les simulations de panne à une base dédiée.

</details>

---

## Page d’accueil publique et thème Keycloak E-Bank

Deux évolutions d’interface ont été ajoutées sans modifier la logique métier, le flux OIDC/PKCE S256, les jetons JWT, les rôles `CLIENT`/`CONSEILLER`, MCP ni Kafka.

### 1. Page d’accueil publique (`/`)

- Accessible sans authentification sur `/` (desktop et mobile).
- Présente **E-Bank**, la **gestion des crédits**, l’**assistant IA**, les **notifications Kafka** et le canal **Telegram** avec une charte vert pétrole cohérente avec l’existant.
- Bouton **Se connecter** redirigeant vers Keycloak avec PKCE S256 et retour vers `/credits`.
- Toutes les routes privées (`/credits`, `/clients`, `/accounts`, `/bot`) restent protégées par des gardes Angular ; les routes `/clients` et `/accounts` restent réservées au rôle `CONSEILLER`.
- La déconnexion ramène sur la page d’accueil publique (`/`).
- Compatibilité conservée : en local (`http://localhost:4200`), API sur `http://localhost:9999` et Keycloak sur `http://localhost:8080` ; en environnement déployé (Azure), API sur `/backend` et Keycloak sur `/auth`.

| Page d’accueil desktop | Version mobile (390 px) |
|---|---|
| [![Page d’accueil publique E-Bank](screenshots/accueil-public.png)](screenshots/accueil-public.png) | [<img src="screenshots/accueil-public-mobile.png" alt="Page d’accueil publique E-Bank sur mobile" width="200">](screenshots/accueil-public-mobile.png) |

### 2. Thème Keycloak 26.8.1 personnalisé (`ebank`)

- Le thème [`ebank`](keycloak/themes/ebank/login/) hérite de [`keycloak.v2`](keycloak/themes/ebank/login/theme.properties). [Compose](compose.yaml) le monte en lecture seule. Les vues et mécanismes d’authentification natifs restent fournis par Keycloak.
- Reprend le logo E-Bank, la palette claire vert pétrole (`#076b60`, `#152e40`, `#f4f7f9`) et la typographie de l’application Angular en remplacement du thème sombre générique.
- Libellés et messages natifs conservés en français (`messages_fr.properties`), y compris les messages d’erreur d’authentification.
- Configuré dans [`keycloak/ebank-realm.json`](keycloak/ebank-realm.json) (`loginTheme: "ebank"`, `defaultLocale: "fr"`). Pour un royaume déjà importé, vérifier que le thème est monté, sélectionner `ebank` dans **Realm settings → Themes → Login theme** et choisir le français dans **Localization**. Cette opération conserve les utilisateurs et les données sans réimport du royaume.

| Connexion E-Bank desktop | Message d’erreur natif en français | Version mobile (390 px) |
|---|---|---|
| [![Connexion Keycloak thème E-Bank](screenshots/keycloak-ebank-connexion.png)](screenshots/keycloak-ebank-connexion.png) | [![Erreur native Keycloak en français](screenshots/keycloak-ebank-erreur.png)](screenshots/keycloak-ebank-erreur.png) | [<img src="screenshots/keycloak-ebank-mobile.png" alt="Connexion Keycloak E-Bank sur mobile" width="180">](screenshots/keycloak-ebank-mobile.png) |

### Validation locale de l’interface

- Compilation Angular de production (`npm run build`) et **10/10 tests unitaires Angular** réussis sous ChromeHeadless (`npm test -- --watch=false --browsers=ChromeHeadless`).
- Vérification navigateur réelle (Playwright + Keycloak 26.8.1) : accès public à `/`, redirection PKCE S256 sur `/credits`, `/clients`, `/accounts` et `/bot`, affichage du thème français et du message d’erreur natif, connexions `CLIENT` (`salma`) et `CONSEILLER` (`nora`), blocage des routes conseiller pour un client et déconnexion vers `/`.

---

## Intégration continue et déploiement

Le [workflow E-Bank](.github/workflows/ebank.yml) s’exécute sur les événements `push`, `pull_request` et `workflow_dispatch`. Pour le [commit `d50a8cc`](https://github.com/ImaneMekkaoui1/ms-agent-ia/commit/d50a8cc14f4d04da4003dc2cdfeaecc07d78655a) de la [PR nº 2](https://github.com/ImaneMekkaoui1/ms-agent-ia/pull/2), les deux vérifications du 26 décembre 2026 ont réussi.

| Exécution GitHub Actions | Job `verify` | Angular sous ChromeHeadless | Postman avec Newman | Job `deploy` |
|---|---|---|---|---|
| [Pull Request nº 51980451507](https://github.com/ImaneMekkaoui1/ms-agent-ia/actions/runs/51980451507) | Réussi | **10/10** | 17/17 assertions REST | Ignoré |
| [Push nº 51980446817](https://github.com/ImaneMekkaoui1/ms-agent-ia/actions/runs/51980446817) | Réussi | **10/10** | 17/17 assertions REST | Ignoré |

Le job `verify` exécute les **13 tests Maven** de [services.xml](services.xml), dont Kafka et Resilience4J, puis les tests Angular. Sur une pile Docker éphémère, il vérifie ensuite Keycloak, Swagger UI, les API REST, les deux rôles, la décision de crédit, la notification et les outils MCP en lecture et en écriture. Le parcours Telegram utilise des messages simulés. La CI n’envoie aucun message réel à Telegram ou Discord et ne teste pas la génération Gemini.

### Correction du parcours Playwright

L’ancienne fonction `login()` attendait le champ `#username` dès l’ouverture de `/`. Depuis l’ajout de l’accueil public, ce champ n’apparaît qu’après un clic sur **Se connecter**. Cette attente provoquait un `TimeoutError` dans `scripts/check-api.cjs:20`.

Le [module de connexion partagé](scripts/browser-login.cjs), utilisé par [check-api.cjs](scripts/check-api.cjs) et [verify.cjs](scripts/verify.cjs), sélectionne le bouton de l’en-tête puis vérifie le formulaire français, le client `ebank-web`, la redirection et PKCE S256. Après authentification, il vérifie le retour sur `/credits` et la réponse HTTP 200 de l’API correspondant au rôle avec un jeton Bearer. Le contrôle de déconnexion vérifie le retour à l’accueil public.

### Périmètre du déploiement automatique

**La CI est validée. Le déploiement automatique vers la VM Azure actuelle est désactivé.** Les deux exécutions ont testé le code sur les runners GitHub. Elles n’ont installé aucun JAR sur Azure.

Le job `deploy` est réservé à une [cible Compose dédiée](#cible-compose-avec-caddy) dans l’environnement `compose-production`. Il requiert le succès de `verify`, la branche `main`, un événement autre qu’une pull request et les deux variables de dépôt `DEPLOY_ENABLED=true` et `DEPLOY_TARGET=dedicated-compose`. La VM Azure qui héberge Nginx et les services Java natifs reste en dehors de cette cible.

---

<div align="center">

**Projet réalisé par Imane Mekkaoui**<br/>
Master Systèmes distribués et intelligence artificielle — Session 2026

</div>
