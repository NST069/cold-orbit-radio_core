# Cold Orbit Radio — Backend & Infrastructure

Backend и инфраструктурная часть Cold Orbit Radio. Продукт состоит из трёх контуров на отдельных VPS и отдельного frontend-репозитория.

## Репозитории продукта

- **Backend:** этот репозиторий — `NST069/cold-orbit-radio_core`.
- **Frontend:** [NST069/cold-orbit-radio](https://github.com/NST069/cold-orbit-radio).

## Архитектура

```mermaid
flowchart LR
    DATA["cor-data<br/>PostgreSQL / Redis"]
    WORKER["cor-worker<br/>TGate / TGFetch / Analyzer<br/>cor-dj / cor-notification"]
    RADIO["cor-radio<br/>Rotation / Liquidsoap<br/>Icecast / Nginx"]
    WEB["Frontend"]
    DATA <--> WORKER
    DATA <--> RADIO
    WORKER <--> RADIO
    WEB -->|REST API| RADIO
    WEB -->|Audio stream| RADIO
    WEB -->|DJ Feed| NOSTR["Nostr relays"]
    WORKER --> NOSTR
```

Подробные схемы, связи, сервисы и event contracts: **[docs/](docs/README.md)**. GitHub отображает Mermaid в Markdown.

## Контуры

- `data/` — PostgreSQL 16, Redis 8, pgAdmin, RedisInsight.
- `worker/` — Telegram integration, ingestion, audio analysis, AI DJ, notifications.
- `radio/` — Rotation, Liquidsoap, Icecast, Nginx и генератор Liquidsoap config.

## Структура репозитория

```text
.
├── data/infra/                # data contour Compose and configs
├── worker/infra/              # worker contour Compose and configs
├── worker/services/           # TGate, TGFetch, Analyzer, DJ, Notification
├── radio/infra/               # radio contour Compose and configs
├── radio/services/            # Rotation and Liquidsoap Generator
├── docs/                      # shared product architecture docs
├── generate-ssl.sh
└── setup-ssl.sh
```

## Основные технологии

- PostgreSQL 16 и Redis 8.
- Java 21 / Spring Boot для Rotation и Notification.
- Kotlin 2.2 / Spring Boot для TGFetch.
- Go 1.27 для `cor-dj`.
- Python 3.12 / Essentia для Analyzer.
- Node.js 24 / Fastify / TDLib для TGate.
- Liquidsoap 2.4.2, Icecast и Nginx.
- Redis Streams для асинхронных межсервисных событий.

## Инфраструктурные принципы

- Сервисы каждого контура объединены локальной Docker bridge network `cornet`.
- Между VPS используется WireGuard; одинаковое имя Docker network на двух хостах не создаёт общую сеть.
- Telegram proxies используются на `cor-worker` и `cor-radio` на уровне deployment.
- Объектное хранилище подключается через S3-compatible API.
- Секреты передаются через environment/secrets и не должны попадать в git.

## Deployment

Compose-файлы находятся в `data/infra/`, `worker/infra/`, `radio/infra/`. Перед запуском подготовить соответствующий `.env` на каждом хосте по `.env.example`, проверить secrets, WireGuard connectivity, storage endpoint и порядок старта зависимостей.

Этот README описывает архитектуру и конфигурацию репозитория, а не подтверждённое runtime-состояние VPS. См. [docs/SERVICES.md](docs/SERVICES.md) и [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md).

## Security

Не коммитить `.env`, Telegram session data, Nostr private keys, SMTP credentials, S3 keys или другие secrets. В документации использовать только имена параметров, никогда реальные значения.
