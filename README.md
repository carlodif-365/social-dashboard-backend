# 📱 Social Dashboard — Backend

Backend completo per una piattaforma social media, sviluppato con **Spring Boot 3**, **PostgreSQL** e autenticazione **JWT**.

---

## 📋 Indice

- [Panoramica del Progetto](#panoramica)
- [Tecnologie Usate](#tecnologie)
- [Struttura del Dominio](#dominio)
- [Architettura](#architettura)
- [Avvio Rapido per il valutatore](#avvio-valutatore)
- [Avvio Rapido](#avvio)
- [Variabili d'Ambiente](#env)
- [API REST — Endpoint](#api)
- [Autenticazione e Ruoli](#auth)
- [API Esterne](#external)
- [Struttura del Progetto](#struttura)

---

## 📌 Panoramica

Social Dashboard è una REST API per una piattaforma social media che permette:

- Registrazione e autenticazione con JWT
- Creazione, modifica e eliminazione di post (testo, immagini, video, link)
- Commenti annidati con reply
- Sistema di reazioni (like, love, haha, wow, sad, angry)
- Hashtag con trending topics
- Sistema di follow/follower
- Notifiche in tempo reale
- Upload immagini profilo via **Cloudinary**
- Feed notizie personalizzato via **NewsAPI**
- Dashboard admin con statistiche

---

## 🛠 Tecnologie

| Tecnologia          | Versione | Utilizzo                |
| ------------------- | -------- | ----------------------- |
| Java                | 21       | Linguaggio              |
| Spring Boot         | 3.2.5    | Framework               |
| Spring Security     | 6.x      | Sicurezza               |
| Spring Data JPA     | 3.x      | Persistenza             |
| Hibernate           | 6.x      | ORM                     |
| PostgreSQL          | 15+      | Database                |
| JWT (JJWT)          | 0.11.5   | Autenticazione          |
| Cloudinary SDK      | 1.36     | Upload immagini         |
| WebFlux (WebClient) | 3.x      | HTTP client per NewsAPI |
| Lombok              | latest   | Riduzione boilerplate   |
| Maven               | 3.x      | Build tool              |

---

## 🗄 Struttura del Dominio

### Tabelle nel Database (9 tabelle)

```
users                  ← Tabella unica (SINGLE_TABLE inheritance)
  ├── role = 'USER'    → RegularUser
  ├── role = 'MODERATOR' → Moderator
  └── role = 'ADMIN'   → Admin

posts
comments               ← Supporta reply (self-referencing con parent_id)
likes                  ← Su post O commenti
hashtags
post_hashtags          ← Tabella di join ManyToMany
notifications
media_files
followers              ← Tabella di join self-referencing (User → User)
```

### Gerarchia (Inheritance)

```
         User (abstract)
        /      |       \
RegularUser  Moderator  Admin
```

Strategia **SINGLE_TABLE**: tutte le sottoclassi condividono la tabella `users`.
La colonna `role` discrimina il tipo (`USER`, `MODERATOR`, `ADMIN`).

### Relazioni principali

- `User` 1:N `Post` — un utente pubblica molti post
- `Post` 1:N `Comment` — un post ha molti commenti
- `Comment` 1:N `Comment` — commenti annidati (reply)
- `Post` 1:N `Like` — un post ha molti like
- `Post` N:M `Hashtag` — via tabella `post_hashtags`
- `Post` 1:N `MediaFile` — un post ha molti media
- `User` N:M `User` — follower/following (tabella `followers`)
- `User` 1:N `Notification` — un utente riceve molte notifiche

---

## 🏗 Architettura

```
src/main/java/com/socialdashboard/
├── config/
│   ├── SecurityConfig.java       ← Spring Security + CORS
│   └── DataInitializer.java      ← Seed dati iniziali
├── controller/
│   ├── AuthController.java       ← /api/auth/**
│   ├── PostController.java       ← /api/posts/**
│   ├── UserController.java       ← /api/users/**
│   ├── CommentController.java    ← /api/posts/{id}/comments/**
│   ├── NotificationController.java ← /api/notifications/**
│   ├── HashtagController.java    ← /api/hashtags/**
│   ├── NewsController.java       ← /api/news/**
│   └── AdminController.java      ← /api/admin/** e /api/moderation/**
├── dto/
│   ├── request/                  ← DTO per le richieste (con validazione)
│   └── response/                 ← DTO per le risposte
├── entity/                       ← Entità JPA
├── exception/
│   ├── GlobalExceptionHandler.java ← Gestione centralizzata errori
│   └── *Exception.java
├── repository/                   ← JPA Repository con query custom
├── security/
│   ├── JwtUtil.java              ← Genera e valida JWT
│   ├── JwtAuthenticationFilter.java ← Filtro HTTP per JWT
│   └── UserDetailsServiceImpl.java
└── service/impl/
    ├── AuthService.java
    ├── PostService.java
    ├── UserService.java
    ├── CloudinaryService.java    ← Integrazione Cloudinary
    └── NewsApiService.java       ← Integrazione NewsAPI
```

---

## 🚀 Avvio Rapido per il valutatore

### Prerequisiti

- Java 21
- Maven 3.x
- PostgreSQL (qualsiasi versione)

### Setup minimo (5 minuti)

**1. Crea il database:**

```sql
CREATE DATABASE social_dashboard;
```

**2. Se le tue credenziali PostgreSQL sono diverse da postgres/postgres,
modifica queste righe in src/main/resources/application.properties:**

```properties
spring.datasource.username=TUO_USERNAME
spring.datasource.password=TUA_PASSWORD
```

---

## 🚀 Avvio Rapido

### Prerequisiti

- Java 21+
- Maven 3.8+
- PostgreSQL 15+
- Account Cloudinary (gratuito su cloudinary.com)
- API key NewsAPI (gratuita su newsapi.org)

### 1. Clona il repository

```bash
git clone https://github.com/carlodif-365/social-dashboard-backend.git
cd social-dashboard
```

### 2. Crea il database PostgreSQL

```sql
CREATE DATABASE social_dashboard;
CREATE USER social_user WITH PASSWORD 'yourpassword';
GRANT ALL PRIVILEGES ON DATABASE social_dashboard TO social_user;
```

### 3. Configura le variabili d'ambiente

Crea un file `.env` nella root (oppure esportali nel terminale):

```bash
export DB_URL=jdbc:postgresql://localhost:5432/social_dashboard
export DB_USERNAME=social_user
export DB_PASSWORD=yourpassword
export JWT_SECRET=404E635266556A586E3272357538782F413F4428472B4B6250645367566B5970
export CLOUDINARY_CLOUD_NAME=your_cloud_name
export CLOUDINARY_API_KEY=your_api_key
export CLOUDINARY_API_SECRET=your_api_secret
export NEWS_API_KEY=your_newsapi_key
```

### 4. Avvia l'applicazione

```bash
mvn spring-boot:run
```

Oppure crea il JAR ed eseguilo:

```bash
mvn clean package -DskipTests
java -jar target/social-dashboard-0.0.1-SNAPSHOT.jar
```

L'applicazione sarà disponibile su: `http://localhost:8080/api`

### 5. Credenziali default (create all'avvio)

| Ruolo     | Email                     | Password   |
| --------- | ------------------------- | ---------- |
| Admin     | admin@socialdashboard.com | Admin1234! |
| Moderator | mod@socialdashboard.com   | Mod1234!   |

---

## 🔐 Variabili d'Ambiente

| Variabile                | Descrizione                              | Default (solo sviluppo)                             |
| ------------------------ | ---------------------------------------- | --------------------------------------------------- |
| `DB_URL`                 | URL JDBC PostgreSQL                      | `jdbc:postgresql://localhost:5432/social_dashboard` |
| `DB_USERNAME`            | Username PostgreSQL                      | `postgres`                                          |
| `DB_PASSWORD`            | Password PostgreSQL                      | `postgres`                                          |
| `JWT_SECRET`             | Chiave segreta JWT (Base64, min 256 bit) | valore hardcoded (NON usare in prod)                |
| `JWT_EXPIRATION`         | Durata access token in ms                | `86400000` (24h)                                    |
| `JWT_REFRESH_EXPIRATION` | Durata refresh token in ms               | `604800000` (7gg)                                   |
| `CLOUDINARY_CLOUD_NAME`  | Cloud name Cloudinary                    | —                                                   |
| `CLOUDINARY_API_KEY`     | API Key Cloudinary                       | —                                                   |
| `CLOUDINARY_API_SECRET`  | API Secret Cloudinary                    | —                                                   |
| `NEWS_API_KEY`           | API Key NewsAPI                          | —                                                   |
| `PORT`                   | Porta del server                         | `8080`                                              |

---

## 🌐 API REST — Endpoint

### Autenticazione (`/api/auth`)

| Metodo | Endpoint         | Auth         | Descrizione           |
| ------ | ---------------- | ------------ | --------------------- |
| POST   | `/auth/register` | ❌           | Registra nuovo utente |
| POST   | `/auth/login`    | ❌           | Login, ritorna JWT    |
| POST   | `/auth/refresh`  | Bearer token | Rinnova access token  |

### Utenti (`/api/users`)

| Metodo | Endpoint                  | Auth | Descrizione                       |
| ------ | ------------------------- | ---- | --------------------------------- |
| GET    | `/users/me`               | ✅   | Profilo utente corrente           |
| PUT    | `/users/me`               | ✅   | Aggiorna profilo                  |
| PATCH  | `/users/me/profile-image` | ✅   | Aggiorna foto profilo (multipart) |
| PATCH  | `/users/me/password`      | ✅   | Cambia password                   |
| GET    | `/users/{id}/profile`     | ❌   | Profilo pubblico utente           |
| POST   | `/users/{id}/follow`      | ✅   | Segui/Unfollow toggle             |
| GET    | `/users/search?q=`        | ❌   | Cerca utenti                      |
| GET    | `/users/suggested`        | ✅   | Utenti suggeriti                  |

### Post (`/api/posts`)

| Metodo | Endpoint                | Auth | Descrizione                 |
| ------ | ----------------------- | ---- | --------------------------- |
| POST   | `/posts`                | ✅   | Crea post                   |
| GET    | `/posts/feed`           | ✅   | Feed personale              |
| GET    | `/posts/{id}`           | ❌   | Dettaglio post              |
| PUT    | `/posts/{id}`           | ✅   | Modifica post (solo autore) |
| DELETE | `/posts/{id}`           | ✅   | Elimina post                |
| POST   | `/posts/{id}/like`      | ✅   | Toggle like/reazione        |
| GET    | `/posts/trending`       | ❌   | Post trending 24h           |
| GET    | `/posts/search?q=`      | ❌   | Cerca post                  |
| GET    | `/posts/hashtag/{name}` | ❌   | Post per hashtag            |
| GET    | `/posts/user/{userId}`  | ❌   | Post di un utente           |

### Commenti (`/api/posts/{postId}/comments`)

| Metodo | Endpoint                          | Auth | Descrizione             |
| ------ | --------------------------------- | ---- | ----------------------- |
| GET    | `/posts/{id}/comments`            | ❌   | Lista commenti          |
| POST   | `/posts/{id}/comments`            | ✅   | Aggiungi commento/reply |
| DELETE | `/posts/{id}/comments/{cid}`      | ✅   | Elimina commento        |
| POST   | `/posts/{id}/comments/{cid}/like` | ✅   | Like commento           |

### Notifiche (`/api/notifications`)

| Metodo | Endpoint                   | Auth | Descrizione            |
| ------ | -------------------------- | ---- | ---------------------- |
| GET    | `/notifications`           | ✅   | Tutte le notifiche     |
| GET    | `/notifications/unread`    | ✅   | Solo non lette         |
| GET    | `/notifications/count`     | ✅   | Badge non lette        |
| PATCH  | `/notifications/{id}/read` | ✅   | Segna come letta       |
| PATCH  | `/notifications/read-all`  | ✅   | Segna tutte come lette |

### Hashtag (`/api/hashtags`)

| Metodo | Endpoint                         | Auth | Descrizione  |
| ------ | -------------------------------- | ---- | ------------ |
| GET    | `/hashtags/trending`             | ❌   | Top hashtag  |
| GET    | `/hashtags/autocomplete?prefix=` | ❌   | Autocomplete |

### Notizie — NewsAPI (`/api/news`)

| Metodo | Endpoint               | Auth | Descrizione                     |
| ------ | ---------------------- | ---- | ------------------------------- |
| GET    | `/news/trending`       | ❌   | Notizie trending                |
| GET    | `/news/personalized`   | ✅   | Notizie basate sui tuoi hashtag |
| GET    | `/news/search?q=`      | ❌   | Cerca articoli                  |
| GET    | `/news/category/{cat}` | ❌   | Notizie per categoria           |

### Admin (`/api/admin` — solo ADMIN)

| Metodo | Endpoint                              | Auth  | Descrizione          |
| ------ | ------------------------------------- | ----- | -------------------- |
| GET    | `/admin/stats`                        | ADMIN | Statistiche globali  |
| GET    | `/admin/users/banned`                 | ADMIN | Utenti bannati       |
| POST   | `/admin/users/{id}/ban`               | ADMIN | Banna utente         |
| POST   | `/admin/users/{id}/unban`             | ADMIN | Riabilita utente     |
| POST   | `/admin/users/{id}/promote-moderator` | ADMIN | Promuovi a Moderator |

### Moderazione (`/api/moderation` — ADMIN + MODERATOR)

| Metodo | Endpoint            | Auth      | Descrizione            |
| ------ | ------------------- | --------- | ---------------------- |
| GET    | `/moderation/users` | MOD/ADMIN | Lista tutti gli utenti |

---

## 🔑 Autenticazione e Ruoli

### Come usare il JWT

1. Fai login → ricevi `accessToken` e `refreshToken`
2. In ogni richiesta protetta, aggiungi l'header:
   ```
   Authorization: Bearer <accessToken>
   ```
3. Quando il token scade (24h), usa il refresh token:
   ```
   POST /api/auth/refresh
   Authorization: Bearer <refreshToken>
   ```

### Ruoli e Permessi

| Ruolo       | Permessi                                                        |
| ----------- | --------------------------------------------------------------- |
| `USER`      | CRUD sui propri post, commenti, like, follow, notifiche         |
| `MODERATOR` | Tutto USER + eliminare post/commenti altrui, lista utenti       |
| `ADMIN`     | Tutto MODERATOR + statistiche, ban/unban, promuovere moderatori |

---

## 🌍 API Esterne

### 1. Cloudinary (Upload Immagini)

- **Cosa fa**: gestisce l'upload e la trasformazione delle immagini
- **Dove è usato**: `POST /users/me/profile-image`, upload media nei post
- **Come si integra**: CloudinaryService usa l'SDK ufficiale per fare upload
  e restituisce un URL pubblico che viene salvato nel DB
- **Trasformazioni automatiche**: le immagini profilo vengono ridimensionate
  a 300x300 con crop intelligente sul volto

### 2. NewsAPI (Feed Notizie)

- **Cosa fa**: fornisce articoli da oltre 70.000 fonti di notizie
- **Dove è usato**: `/api/news/**`
- **Come si integra**: NewsApiService usa Spring WebClient per chiamate async
- **Personalizzazione**: `/news/personalized` usa gli hashtag più popolari
  della piattaforma per filtrare le notizie rilevanti

---

## 📦 Formato Risposte

### Successo

```json
{
  "id": 1,
  "content": "Il mio primo post!",
  "createdAt": "2024-01-15T10:30:00",
  ...
}
```

### Errore

```json
{
  "timestamp": "2024-01-15T10:30:00",
  "status": 400,
  "error": "Validation Failed",
  "message": "Dati non validi: controlla i campi evidenziati",
  "path": "/api/posts",
  "validationErrors": {
    "content": "Il contenuto del post non può essere vuoto"
  }
}
```

[#avvio-valutatore]: #Avvio-valutatore
