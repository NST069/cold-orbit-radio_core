# Roadmap и GitHub Issues

> Состояние на 31 декабря 2026 года. Все 19 открытых Issues считаются актуальными по подтверждению владельца проекта. Этот документ — сводка, не замена GitHub Issues: детали и acceptance criteria остаются в самих задачах.

## 1. Radio Intelligence

### AI DJ
- [#92 — Topic Engine](https://github.com/NST069/cold-orbit-radio_core/issues/92): самостоятельный редакционный контент AI DJ; каталог тем, `PostSeed`, история тем, дедупликация и контекст последних публикаций. Первая версия не требует внешних API для каталога.

### Rotation
- [#91 — Multi-dimensional Track Compatibility Strategy](https://github.com/NST069/cold-orbit-radio_core/issues/91): расширение Harmonic Strategy. Сочетать Camelot Key / Scale и BPM с energy, rhythm, timbre и dynamic features; разнести Compatibility и Progression; конфигурируемые веса, fallback и обработка отсутствующих признаков.
- [#67 — Аудит scheduled jobs](https://github.com/NST069/cold-orbit-radio_core/issues/67): расписания, дублирование логики, ответственность jobs, обработка ошибок и параллельные запуски.
- [#36 — Перейти от polling к событиям Liquidsoap](https://github.com/NST069/cold-orbit-radio_core/issues/36): надёжно определять смену трека через callbacks/events и сократить polling.
- [#39 — Мягкий рестарт Liquidsoap](https://github.com/NST069/cold-orbit-radio_core/issues/39): выполнять restart на границе трека без обрыва текущего playback.
- [#37 — DLQ и наблюдаемость обработки треков](https://github.com/NST069/cold-orbit-radio_core/issues/37): сохранять ошибки по стадиям DOWNLOAD / PREPARE / ENQUEUE / PLAYBACK / CLEANUP.
- [#32 — Статусная модель очереди](https://github.com/NST069/cold-orbit-radio_core/issues/32): формальная state machine для `CREATED`, `DOWNLOADING`, `READY`, `QUEUED`, `PLAYING`, `PLAYED`, `FAILED`.

## 2. Reliability & Operations
- [#35 — Метрики и обработка отказов](https://github.com/NST069/cold-orbit-radio_core/issues/35): доступность PostgreSQL, Redis, storage и внешних сервисов; latency/error metrics; retries; stuck jobs; Rotation queue metrics; recovery; circuit breaker там, где он нужен.
- [#76 — Retry для Notification](https://github.com/NST069/cold-orbit-radio_core/issues/76): retry policy, backoff, лимит попыток, классификация временных/постоянных ошибок, independent scrobbling retries и ручной повтор окончательно неудачных операций.
- [#87 — Рефакторинг `schedule_missing_analyses()`](https://github.com/NST069/cold-orbit-radio_core/issues/87): разнести orchestration и SQL, инкапсулировать outbox inserts, сохранить транзакционность и `FOR UPDATE SKIP LOCKED`; отдельно оценить ORM.

## 3. Integrations & Notifications
- [#77 — Группировка событий ошибок для email](https://github.com/NST069/cold-orbit-radio_core/issues/77): агрегировать повторяющиеся ошибки, ограничивать почтовый шум и немедленно отправлять критические события.
- [#78 — Внешний почтовый провайдер](https://github.com/NST069/cold-orbit-radio_core/issues/78): выбрать SMTP/API provider и настроить production delivery.
- [#80 — Telegram-уведомления](https://github.com/NST069/cold-orbit-radio_core/issues/80): уведомления о критических событиях, получатели и типы уведомлений. Issue помечен Low Priority.
- [#44 — Libre.fm API 2.0](https://github.com/NST069/cold-orbit-radio_core/issues/44): исследовать authentication, now playing, submission и совместимость с текущим API 1.2.1.

## 4. Telegram ingestion — технический backlog
- [#27 — Pipeline скачивания файлов через TGate](https://github.com/NST069/cold-orbit-radio_core/issues/27): отдельная сущность `DownloadJob`, состояния обработки, retry и аудит ошибок.
- [#24 — Retry для Pending Tracks](https://github.com/NST069/cold-orbit-radio_core/issues/24): классификация `FailureReason` и разные сценарии повторов / окончательного удаления.
- [#25 — Перенести пагинацию на инфраструктурный Telegram adapter](https://github.com/NST069/cold-orbit-radio_core/issues/25): скрыть Telegram pagination от TGFetch.
- [#26 — Первый запрос TGate возвращает один пост](https://github.com/NST069/cold-orbit-radio_core/issues/26): исправить неполный результат первого запроса `/messages/:chatId`.

## 5. Documentation
- [#28 — Документация для сервисов](https://github.com/NST069/cold-orbit-radio_core/issues/28): в issue отмечен готовым только TGate; TGFetch, Rotation, Liquidsoap, Liquidsoap Generator, Icecast и Gateway ранее оставались незакрытыми. Эта документация закрывает системное описание архитектуры и сервисов, но issue следует закрывать только после проверки всех перечисленных пунктов и детализации документации каждого сервиса.

## 6. Планируемые направления без отдельных Issues
- Private Nostr relay внутри `cor-radio` для чтения радио-событий фронтендом.
- Metrics collector на `cor-data` — реализация мониторинга в рамках/рядом с #35.
- Public Nostr relay / federation — отложенное развитие.
- Локальная LLM — отложена; предпочтительное место для экспериментов ранее обозначалось `cor-worker`.
- Несколько DJ personalities (например, trainee) — будущее расширение `cor-dj`.
- Возможные frontend-направления: PWA, PiP и browser extension.

## 7. Правила ведения roadmap
- GitHub Issues — источник статуса, acceptance criteria и истории обсуждения.
- `docs/ROADMAP.md` — обзор по направлениям; обновлять при изменении состава/смысла задач.
- Не закрывать issue только потому, что часть кода появилась: сверять acceptance criteria с текущей реализацией.
- Идеи без issue маркировать как planned / exploration, а не как committed work.
- При переносе backend-задачи в frontend или наоборот сохранять ссылки на исходные Issues.
