# logging_config.py
import logging.config

def configure_logging(level: str = "INFO") -> None:
    logging.config.dictConfig({
        "version": 1,
        "disable_existing_loggers": False,   # важно!
        "formatters": {
            "default": {
                "format": "%(asctime)s [%(levelname)s] %(name)s: %(message)s",
            },
        },
        "handlers": {
            "console": {
                "class": "logging.StreamHandler",
                "formatter": "default",
                "stream": "ext://sys.stderr",
            },
        },
        "root": {"level": level, "handlers": ["console"]},
        # # точечные переопределения, если нужно:
        # "loggers": {
        #     "app.services": {"level": "DEBUG"},        # для разработки
        #     "urllib3":       {"level": "WARNING"},     # заткнуть шумную библиотеку
        # },
    })