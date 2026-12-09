FROM python:3.12-slim-bookworm AS base

ENV PYTHONUNBUFFERED=1 \
    PYTHONDONTWRITEBYTECODE=1

WORKDIR /app

COPY pyproject.toml .
COPY src ./src

RUN python -m pip install --no-cache-dir .


FROM base AS test

RUN python -m pip install --no-cache-dir pytest

COPY tests ./tests

CMD ["python", "-m", "pytest", "-v"]


FROM base AS runtime

WORKDIR /app

COPY db ./db
COPY application.yml .

CMD ["python", "-m", "cor_analyzer.main"]