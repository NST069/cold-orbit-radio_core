# Контуры и сервисы Cold Orbit Radio

## 1. cor-data

| Компонент | Технологии | Ответственность |
|---|---|---|
| `cor-postgres` | PostgreSQL 16 | Каталог, метаданные, анализ, история воспроизведения, Rotation и DJ state |
| `cor-redis` | Redis 8 Alpine | Redis Streams, события и межсервисная координация |
| `cor-pgadmin` | pgAdmin 4 | Администрирование PostgreSQL |
| `cor-redis-insight` | RedisInsight | Просмотр Redis и Streams |

Compose: `data/infra/docker-compose.yml`. PostgreSQL и Redis привязаны к приватному адресу `10.10.0.1`; pgAdmin и RedisInsight — к localhost хоста.

PostgreSQL: `listen_addresses='*'`, `max_connections=30`, `shared_buffers=128MB`. Redis: AOF (`appendfsync everysec`), RDB snapshots, `maxmemory 128mb`, `noeviction`.

**Риск:** суммарные Compose memory limits компонентов — около 1120 MB при 1 GB RAM на хосте. Это не гарантированное потребление, но возможен OOM при одновременных пиках.

## 2. cor-worker

Compose: `worker/infra/docker-compose.yml`. Сервисы находятся во внутренней Docker-сети; межхостовые зависимости идут через WireGuard.

### TGate
- Node.js 24 Alpine, Fastify 5.12.10, TDLib через `prebuilt-tdlib` / `tdl`.
- Внутренний HTTP port: `3000`.
- Изолирует Telegram/TDLib API от бизнес-логики TGFetch.
- Маршруты: `/channels/by-username/:username`, `/messages/:chatId`, `/files/by-remote/:remoteFileId`, `DELETE /files/:fileId`, `/health`, `/on`, `/me`, `/docs`.

### TGFetch
- Kotlin 2.2.21, Java 21, Spring Boot 4.0.6.
- JPA, Liquibase, PostgreSQL, Redis, WebFlux/Reactor, Kotlin coroutines.
- Работа с метаданными через jaudiotagger и Apache Tika; загрузка audio objects через MinIO SDK / S3-compatible API.
- Синхронизирует Telegram-каналы и посты, извлекает музыкальные файлы, сохраняет каталог и ставит задачи аудиоанализа.

### Analyzer
- Python 3.12, Essentia `2.1b6.dev1389`, PostgreSQL, Redis, boto3, PyYAML.
- Анализирует duration, sample rate, channels, bitrate, codec, BPM/confidence, key, scale, key strength, danceability, integrated loudness, loudness range, dynamic complexity, brightness, bass ratio, onset rate.
- Job states: `PENDING`, `PROCESSING`, `COMPLETED`, `FAILED`; max 5 attempts, recovery зависшей обработки и retry.
- Profile: `music_features_v1`.

### cor-dj
- Go 1.27.5, module `cor-dj`, pgx/v5, go-redis/v9.
- Отдельная PostgreSQL schema: `dj`.
- Внешний OpenAI-compatible Chat Completions API; base URL, key, model и timeout задаются конфигурацией.
- Читает музыкальный контекст и library statistics, генерирует playback strategy, обрабатывает запуск стратегии и генерирует редакционные публикации.
- Personality: интернет-друг — естественный, раскованный, музыкально вовлечённый; не официальный ведущий и не однообразный комментатор трека.

### cor-notification
- Java 21, Spring Boot 4.1.1.
- Nostr library: `xyz.tcheeric:nostr-java-api:2.4.5`.
- Application port: `8082`.
- Redis event routing, Nostr publishing, Last.fm / Libre.fm scrobbling, email и обработка ошибок.
- Nostr private key монтируется как secret; relay list читается из JSON config.

**Проверить при deployment audit:** Dockerfile Notification содержит `EXPOSE 8080`, а application config и Compose healthcheck используют `8082`. Mail host `mailpit` задан в конфигурации, но Mailpit не входит в worker production Compose.

## 3. cor-radio

Compose: `radio/infra/docker-compose.yml`.

### Rotation
- Java 21, Spring Boot 4.0.6, hexagonal architecture (`domain`, `application`, `infrastructure`).
- PostgreSQL, Redis Streams, S3-compatible storage, Liquidsoap Telnet и Icecast status.
- Отбирает READY tracks, строит очередь, хранит playback state/history и track statistics, предоставляет REST API, обрабатывает Liquidsoap webhooks и DJ strategy events.
- Текущая конфигурация выбора: `dj`; в коде также есть harmonic и random стратегии.
- API: `GET /`, `GET /now-playing`, `GET /history`, webhook `/webhooks/liquidsoap`; общий prefix `/api/v1`.

### Liquidsoap
- Image: `savonet/liquidsoap:v2.4.2`.
- Queue: `request.queue(id="coldorbit")`.
- Crossfade 3 sec; Icecast mount `radio.mp3`.
- Telnet port `1234` для управления queue и получения playback state.
- Webhook events: `track_start`, `track_end`, `track_scrobble`, `queue_empty`.

### Icecast
- Image: `moul/icecast`; internal port `8000`.
- Отдаёт mount `radio.mp3` через Nginx.

### Nginx
- Image: `nginx:alpine`; host mapping `80:80`, `8443:443`.
- Публичные HTTP/HTTPS entrypoints, API reverse proxy и stream proxy.
- `/api/` проксируется к Rotation с внутренним prefix `/api/v1/`.
- Stream endpoints: `/radio.mp3`, `/stream`, `/listen`; buffering/cache отключены, timeout увеличен.

**Проверить при deployment audit:** HTTP redirect Nginx отправляет на стандартный HTTPS port `443`, тогда как Compose публикует TLS container port `443` на host port `8443`. Внешний proxy/port forwarding может компенсировать это, но Compose сам по себе этого не доказывает.

### Liquidsoap Generator
- Образ `cor-liquidsoap-generator:1.0.0`.
- Подставляет environment variables в `templates/radio_template.liq`, генерирует `radio_new.liq`.
- Проверяет конфигурацию через `liquidsoap --check` в Docker.
- `checkRestart.sh` заменяет рабочий config и перезапускает `cor-liquidsoap`.
- В Compose работает как one-shot initializer (`restart: no`) и получает Docker socket.

## 4. Frontend

Репозиторий: [NST069/cold-orbit-radio](https://github.com/NST069/cold-orbit-radio).

- Version `3.0.0`; React `^19.2.3`, TypeScript `^5.9.3`.
- Mantine `^9.9.2`, Tabler Icons, Framer Motion `^15.0.3`, `nostr-tools ^2.27.0`.
- Build tooling: CRACO 7.1 + React Scripts 5.0.1.
- UI: Header, NowPlaying, AudioPlayer, TrackHistory, RadioClosed, DjFeed / DjPost, AudioVisualizer.
- `useRadio` загружает radio info, now-playing и history каждые 10 секунд; последняя успешная информация сохраняется при fetch error.
- Audio player использует Icecast stream URL из environment.
- DJ Feed использует `SimplePool`, читает kind `1`, удаляет дубликаты и сортирует публикации по времени.
- Mood types: `neutral`, `energetic`, `melancholic`, `dark`, `dreamy`, `aggressive`, `euphoric`, `groovy`, `hypnotic`, `intimate`.

## 5. Межсервисные связи

| Откуда | Куда | Канал | Назначение |
|---|---|---|---|
| TGFetch | TGate | HTTP | Telegram channels, messages, files |
| TGFetch | PostgreSQL | SQL | Track catalog and file metadata |
| TGFetch | S3-compatible storage | S3 API | Audio objects |
| TGFetch | Analyzer | Redis Streams | Analysis jobs |
| Analyzer | PostgreSQL | SQL | Analysis results and status |
| Backend services | Redis | Redis Streams | Async events |
| Rotation | PostgreSQL | SQL | Candidate tracks, queue and playback state |
| Rotation | Liquidsoap | Telnet | Enqueue / inspect playback |
| Liquidsoap | Rotation | HTTP webhook | Track lifecycle events |
| Liquidsoap | Icecast | Icecast source protocol | Audio stream |
| Nginx | Rotation / Icecast | HTTP proxy | Public API and stream |
| DJ | LLM provider | HTTPS | Strategy and post generation |
| DJ | Notification | Redis Streams | `DJ_POST_GENERATED` |
| Notification | Nostr relays | WebSocket / Nostr | Publish DJ posts |
| Frontend | Rotation | HTTP | Radio info, current track, history |
| Frontend | Icecast | HTTP audio | Listen to stream |
| Frontend | Nostr relays | WebSocket / Nostr | Read DJ Feed |

## 6. Внешние runtime-зависимости

Telegram proxies на worker/radio задаются на уровне deployment, не как отдельные Compose services. WireGuard обеспечивает private connectivity. S3-compatible storage, LLM provider и Nostr relays — внешние зависимости. Собственный private Nostr relay пока planned.

## 7. Операционные проверки

- `cor-data`: 1 GB RAM при суммарных Compose memory limits около 1120 MB.
- Notification: `EXPOSE 8080` versus application/healthcheck port `8082`.
- Nginx: host HTTPS mapping `8443:443` versus redirect to port `443`.
- Radio Compose задаёт `TZ=Europe/Moscow`; подтвердить, что это ожидаемая timezone станции.
- Mailpit host указан в Notification config, но service отсутствует в worker production Compose.
- Runtime storage endpoint/provider сверять с deployment env; `.env.example` не доказывает production settings.
