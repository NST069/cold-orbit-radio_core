from dataclasses import asdict
from pathlib import Path
from datetime import timedelta

from cor_analyzer.application.commands.analyze_track_command import AnalyzeTrackCommand
from cor_analyzer.domain.models.analysis_status_event import AnalysisStatusEvent
from cor_analyzer.domain.enums.analysis_status import AnalysisStatus
from cor_analyzer.domain.enums.analysis_outcome import AnalysisOutcome
from cor_analyzer.domain.enums.analysis_error_code import AnalysisErrorCode
from cor_analyzer.domain.exceptions.analysis_error import AnalysisError
from cor_analyzer.domain.models.analysis_result import AnalysisResult
from cor_analyzer.domain.ports.analysis_repository import AnalysisRepository
from cor_analyzer.domain.ports.audio_analyzer import AudioAnalyzer
from cor_analyzer.domain.ports.audio_storage import AudioStorage
from cor_analyzer.infrastructure.audio.file_hash import calculate_sha256


class AnalyzeTrackService:

    def __init__(
        self,
        repository: AnalysisRepository,
        storage: AudioStorage,
        analyzer: AudioAnalyzer,
        analysis_profile: str,
        analyzer_version: str,
        max_attempts: int,
        base_delay: timedelta,
    ) -> None:
        self._repository = repository
        self._storage = storage
        self._analyzer = analyzer
        self._analysis_profile = analysis_profile
        self._analyzer_version = analyzer_version
        self._max_attempts = max_attempts
        self._base_delay = base_delay

    def execute(self, command: AnalyzeTrackCommand) -> AnalysisOutcome:
        self._repository.create_analysis(
            track_file_id=command.track_file_id,
            audio_hash=command.audio_hash,
            analysis_profile=self._analysis_profile,
            analyzer_version=self._analyzer_version,
        )

        if not self._repository.mark_processing(
            track_file_id=command.track_file_id,
            max_attempts=self._max_attempts,
        ):
            return AnalysisOutcome.SKIPPED

        try:
            with self._storage.download(command.storage_key) as file_path:
                try:
                    actual_hash = calculate_sha256(file_path)
                except OSError as error:
                    raise AnalysisError(
                        AnalysisErrorCode.FILE_READ_FAILED,
                        str(error),
                    ) from error

                audio_hash = actual_hash

                if command.audio_hash is not None:
                    self._verify_hash(actual_hash, command.audio_hash)

                try:
                    features = self._analyzer.analyze(file_path)
                except AnalysisError:
                    raise
                except Exception as error:
                    raise AnalysisError(
                        AnalysisErrorCode.AUDIO_ANALYSIS_FAILED,
                        str(error),
                    ) from error

        except AnalysisError as error:
            self._fail(command.track_file_id, audio_hash, error)
            return AnalysisOutcome.FAILED

        except OSError as error:
            analysis_error = AnalysisError(
                AnalysisErrorCode.S3_DOWNLOAD_FAILED,
                str(error),
            )
            self._fail(command.track_file_id, audio_hash, analysis_error)
            return AnalysisOutcome.FAILED

        except Exception as error:
            analysis_error = AnalysisError(
                AnalysisErrorCode.INTERNAL_ERROR,
                str(error),
            )
            self._fail(command.track_file_id, audio_hash, analysis_error)
            return AnalysisOutcome.FAILED

        result = AnalysisResult(
            track_file_id=command.track_file_id,
            audio_hash=audio_hash,
            analysis_profile=self._analysis_profile,
            analyzer_version=self._analyzer_version,
            **asdict(features),
        )

        event = AnalysisStatusEvent(
            track_file_id=command.track_file_id,
            audio_hash=audio_hash,
            status=AnalysisStatus.COMPLETED,
        )

        self._repository.complete_analysis(
            result=result,
            event=event,
            audio_hash=audio_hash,
        )

        return AnalysisOutcome.COMPLETED

    @staticmethod
    def _verify_hash(actual_hash: str, expected_hash: str) -> None:

        if actual_hash.lower() != expected_hash.lower():
            raise AnalysisError(
                AnalysisErrorCode.HASH_MISMATCH,
                f"expected={expected_hash}, actual={actual_hash}",
            )

    def _fail(self, track_file_id, audio_hash, error: AnalysisError) -> None:
        event = AnalysisStatusEvent(
            track_file_id=track_file_id,
            audio_hash=audio_hash,
            status=AnalysisStatus.FAILED,
            error_code=error.code,
            error_message=str(error),
        )

        self._repository.fail_analysis(
            track_file_id=track_file_id,
            error_code=error.code,
            error_message=str(error),
            max_attempts=self._max_attempts,
            base_delay=self._base_delay,
            event=event,
            audio_hash=audio_hash,
        )