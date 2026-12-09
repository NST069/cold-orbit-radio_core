import json
import logging

import redis

from cor_analyzer.application.commands.analyze_track_command import (
    AnalyzeTrackCommand,
)
from cor_analyzer.application.services.analyze_track_service import (
    AnalyzeTrackService,
)
from cor_analyzer.domain.enums.analysis_outcome import AnalysisOutcome
from cor_analyzer.infrastructure.redis.models.analyze_track_payload import (
    AnalyzeTrackPayload,
)
from cor_analyzer.infrastructure.redis.models.stream_event import StreamEvent
from cor_analyzer.infrastructure.redis.models.stream_message import StreamMessage
from cor_analyzer.infrastructure.redis.redis_connection import RedisConnection

from cor_analyzer.bootstrap.config.app_config import RedisStreamConfig


logger = logging.getLogger(__name__)


class RedisStreamConsumer:

    def __init__(
        self,
        connection: RedisConnection,
        config: RedisStreamConfig,
        analyze_track_service: AnalyzeTrackService,
    ) -> None:
        self._connection = connection
        self._config = config
        self._analyze_track_service = analyze_track_service
        self._running = False

    def _ensure_group(self) -> None:
        try:
            self._connection.client.xgroup_create(
                name=self._config.name,
                groupname=self._config.consumer_group,
                id="0",
                mkstream=True,
            )
        except redis.exceptions.ResponseError as error:
            if "BUSYGROUP" not in str(error):
                raise

    def _process_message(self, message: StreamMessage) -> bool:
        try:
            if message.event.event_type != self._config.event_type:
                raise ValueError(
                    f"Unsupported event type: {message.event.event_type}"
                )

            payload = AnalyzeTrackPayload.from_dict(
                message.event.payload,
            )

            command = AnalyzeTrackCommand(
                track_file_id=payload.track_file_id,
                storage_key=payload.storage_key,
                audio_hash=payload.audio_hash,
            )

            outcome = self._analyze_track_service.execute(command)

            if outcome not in (
                AnalysisOutcome.COMPLETED,
                AnalysisOutcome.SKIPPED,
                AnalysisOutcome.FAILED,
            ):
                raise RuntimeError(f"Unexpected analysis outcome: {outcome}")

            acked = self._connection.client.xack(
                self._config.name,
                self._config.consumer_group,
                message.message_id,
            )

            logger.info(
                "Message %s acknowledged: %s",
                message.message_id,
                acked,
            )

            if acked:
                self._connection.client.xdel(
                    self._config.name,
                    message.message_id,
                )

            logger.info(
                "Message %s processed with outcome %s",
                message.message_id,
                outcome,
            )

            return True

        except Exception:
            logger.exception(
                "Failed to process message %s",
                message.message_id,
            )
            return False

    def _recover_pending(self) -> None:
        logger.info("Recovering pending Redis messages")

        while True:
            response = self._connection.client.xreadgroup(
                groupname=self._config.consumer_group,
                consumername=self._config.consumer_name,
                streams={self._config.name: "0"},
                count=1,
            )
            print(response)

            if not response or not any(entries for _, entries in response):
                break

            for _, entries in response:
                for message_id, fields in entries:
                    logger.info("Got message %s", message_id)
                    message = self._deserialize_message(
                        message_id,
                        fields,
                    )

                    if not self._process_message(message):
                        return

        logger.info("Pending message recovery completed")

    @staticmethod
    def _deserialize_message(
        message_id: str,
        fields: dict[str, str],
    ) -> StreamMessage:
        event = StreamEvent(
            event_id= fields["eventId"],
            event_type=fields["type"],
            created_at=fields["createdAt"],
            expires_at=fields["expiresAt"],
            payload=json.loads(fields["payload"]),
        )

        return StreamMessage(
            message_id=message_id,
            event=event,
        )

    def run(self) -> None:
        logger.info("Ensuring consumer group")
        self._ensure_group()

        logger.info("Recovering pending messages")
        self._recover_pending()

        self._running = True

        logger.info("Redis consumer started")

        logger.info(
            "Redis consumer started: stream=%s group=%s consumer=%s",
            self._config.name,
            self._config.consumer_group,
            self._config.consumer_name,
        )

        while self._running:
            response = self._connection.client.xreadgroup(
                groupname=self._config.consumer_group,
                consumername=self._config.consumer_name,
                streams={self._config.name: ">"},
                count=self._config.batch_size,
                block=self._config.block_timeout_ms,
            )

            if response:
                logger.info("Received %d stream batches", len(response))

            for _, entries in response:
                for message_id, fields in entries:
                    try:
                        message = self._deserialize_message(
                            message_id,
                            fields,
                        )
                    except Exception:
                        logger.exception(
                            "Failed to deserialize message %s",
                            message_id,
                        )
                        continue

                    self._process_message(message)

    def close(self) -> None:
        self._running = False