from cor_analyzer.bootstrap.container import Container

from cor_analyzer.logging_config import configure_logging
configure_logging()

def main() -> None:
    container = Container()

    try:
        container.open()
        print("Cold Orbit Radio Analyzer started")

        print("Starting Redis consumer")
        container.consumer.run()
        print("Redis consumer started. Or not")

    finally:
        container.close()


if __name__ == "__main__":
    main()