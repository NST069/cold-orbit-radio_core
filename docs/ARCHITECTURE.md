# Архитектура Cold Orbit Radio

> Общая архитектура продукта. Снимок репозиториев на 31 декабря 2026 года. Фактическое состояние production-инфраструктуры требует отдельной проверки на VPS.

## Продукт и репозитории

Cold Orbit Radio — self-hosted интернет-радиостанция с автоматической ротацией музыкальной библиотеки, аудиоанализом, AI DJ, веб-интерфейсом и публикациями в Nostr.

- Backend: [NST069/cold-orbit-radio_core](https://github.com/NST069/cold-orbit-radio_core).
- Frontend: [NST069/cold-orbit-radio](https://github.com/NST069/cold-orbit-radio).

Репозитории раздельные, но архитектурно это один продукт. Общая документация хранится здесь, в `docs/`; frontend README ссылается на неё.

## Три инфраструктурных контура

```mermaid
flowchart TB
    subgraph DATA["cor-data — data contour"]
        PG[(PostgreSQL 16)]
        R[(Redis 8)]
        PGA[pgAdmin]
        RI[RedisInsight]
        PGA --> PG
        RI --> R
    end

    subgraph WORKER["cor-worker — integration / deep backend"]
        TG[TGate]
        TGF[TGFetch]
        AN[Analyzer]
        DJ[cor-dj]
        NO[cor-notification]
        TG -->|HTTP / TDLib adapter| TGF
    end

    subgraph RADIO["cor-radio — radio contour"]
        ROT[Rotation]
        LQ[Liquidsoap]
        ICE[Icecast]
        NGINX[Nginx]
        GEN[Liquidsoap Generator]
        ROT -->|Telnet queue control| LQ
        LQ -->|audio stream| ICE
        ICE --> NGINX
        GEN -->|validate / replace config / restart| LQ
        LQ -->|webhooks| ROT
    end

    TGF <--> PG
    AN <--> PG
    ROT <--> PG
    DJ <--> PG
    TGF <--> R
    AN <--> R
    ROT <--> R
    DJ <--> R
    NO <--> R
```

### cor-data

- PostgreSQL 16 — каталог треков, файлы и метаданные, результаты анализа, история воспроизведения, состояние Rotation и AI DJ.
- Redis 8 — Redis Streams, события, межсервисная координация и временное состояние.
- pgAdmin и RedisInsight — административные интерфейсы.
- Metrics collector — возможное будущее расширение, не входит в текущий Compose.

### cor-worker

- TGate — Telegram / TDLib HTTP adapter.
- TGFetch — синхронизация Telegram-каналов, извлечение и хранение музыкальных файлов.
- Analyzer — аудиоанализ через Essentia.
- `cor-dj` — генерация музыкальных стратегий и редакционных публикаций через LLM.
- `cor-notification` — маршрутизация событий, Nostr, scrobbling и email.

### cor-radio

- Rotation — каталог доступных треков, стратегия выбора, очередь, playback state и REST API.
- Liquidsoap — воспроизведение и управление аудиопотоком.
- Icecast — stream server.
- Nginx — внешний HTTPS/API/stream reverse proxy.
- Liquidsoap Generator — подготовка и валидация Liquidsoap-конфигурации перед рестартом.
- Private Nostr relay — запланированное расширение, не считать текущим развернутым сервисом.

## Размещение и сеть

По данным владельца проекта:

- `cor-worker`: Amsterdam VPS, 2 GB RAM, 1 vCPU, 40 GB disk.
- `cor-radio`: Amsterdam VPS, 2 GB RAM, 1 vCPU, 40 GB disk.
- `cor-data`: отдельный VPS, 1 GB RAM, 1 vCPU, 10 GB disk.
- Telegram proxies используются на `cor-worker` и `cor-radio`.
- Между серверами настроен WireGuard.

Docker-сеть `cornet` создаётся отдельно на каждом хосте. Это не общая сеть между VPS. Межхостовое соединение идёт через WireGuard и приватные адреса.

## Основные потоки

### Загрузка музыки

```mermaid
sequenceDiagram
    participant TG as Telegram
    participant Gate as TGate
    participant Fetch as TGFetch
    participant DB as PostgreSQL
    participant S3 as S3-compatible storage
    participant Redis as Redis Streams
    participant Analyzer

    Fetch->>Gate: channel / messages / file requests
    Gate->>TG: TDLib requests
    TG-->>Gate: messages and media
    Gate-->>Fetch: metadata / file content
    Fetch->>S3: upload audio object
    Fetch->>DB: tracks, track_files, jobs
    Fetch->>Redis: analysis request
    Redis-->>Analyzer: analysis job
    Analyzer->>S3: download audio for analysis
    Analyzer->>DB: track_analysis + status
```

### Подбор и воспроизведение

```mermaid
sequenceDiagram
    participant Rotation
    participant DB as PostgreSQL
    participant LS as Liquidsoap
    participant Ice as Icecast
    participant Web as Nginx / listeners

    Rotation->>DB: find READY tracks + analysis
    Rotation->>LS: enqueue via Telnet
    LS->>Ice: audio mount radio.mp3
    Ice->>Web: stream
    LS-->>Rotation: track lifecycle webhooks
    Rotation->>DB: playback history and track stats
```

### AI DJ и Nostr

```mermaid
sequenceDiagram
    participant Rotation
    participant Redis
    participant DJ as cor-dj
    participant DB as PostgreSQL
    participant LLM as External LLM API
    participant Notify as cor-notification
    participant Relay as Nostr relays

    Rotation->>Redis: DJ_STRATEGY_REQUESTED
    Redis-->>DJ: cor.events.dj.incoming.v1
    DJ->>DB: read library statistics / persist request
    DJ->>LLM: generate playback strategy
    LLM-->>DJ: strategy JSON
    DJ->>Redis: DJ_STRATEGY_GENERATED
    Redis-->>Rotation: cor.events.rotation.incoming.v1
    Rotation->>LS: enqueue selected tracks
    Rotation->>Redis: DJ_STRATEGY_STARTED
    Redis-->>DJ: strategy started event
    DJ->>LLM: generate DJ post
    DJ->>Redis: DJ_POST_GENERATED
    Redis-->>Notify: cor.events.notification.incoming.v1
    Notify->>Relay: publish Nostr text note
```

## Frontend и внешние системы

Frontend взаимодействует с backend по независимым каналам:

1. HTTP API Rotation через Nginx: `/api/` проксируется к внутреннему `/api/v1/`.
2. Audio stream Icecast через Nginx: `/radio.mp3`, `/stream`, `/listen`.
3. DJ Feed читает Nostr relays напрямую через `nostr-tools`, не через Rotation API.

Внешние системы: Telegram, S3-compatible object storage, LLM provider, Nostr relays, Last.fm и Libre.fm. Владелец ранее указывал Yandex Object Storage, но фактический runtime endpoint нужно проверять отдельно.

## Архитектурные принципы

- Один продукт, два source repositories.
- Три инфраструктурных контура с разными зонами ответственности.
- PostgreSQL — долговременное состояние; Redis Streams — асинхронное взаимодействие.
- Outbox / Inbox и идемпотентность обеспечивают надёжную доставку событий.
- Rotation управляет очередью, Liquidsoap исполняет воспроизведение.
- `cor-dj` генерирует стратегию и посты, но не управляет Liquidsoap напрямую.
- Notification — точка маршрутизации внешних уведомлений и публикаций.
- Секреты и реальные `.env` не хранятся в документации.

## Запланировано, но не внедрено

- Private Nostr relay на `cor-radio`.
- Metrics collector на `cor-data`.
- Public Nostr relay / federation.
- Локальная LLM.
- Несколько DJ personalities.
