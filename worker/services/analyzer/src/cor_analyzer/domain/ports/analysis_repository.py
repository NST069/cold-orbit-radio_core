from datetime import timedelta
from typing import Protocol
from uuid import UUID

from cor_analyzer.domain.models.analysis_result import AnalysisResult
from cor_analyzer.domain.models.retry_task import RetryTask
from cor_analyzer.domain.enums.analysis_error_code import AnalysisErrorCode
from cor_analyzer.domain.models.analysis_status_event import AnalysisStatusEvent


class AnalysisRepository(Protocol):
    def create_analysis(
        self,
        track_file_id: UUID,
        audio_hash: str | None,
        analysis_profile: str,
        analyzer_version: str,
    ) -> None: ...

    def mark_processing(
        self, 
        track_file_id: UUID, 
        max_attempts: int
    ) -> bool: ...

    def complete_analysis(
        self,
        result: AnalysisResult,
        event: AnalysisStatusEvent,
        audio_hash: str | None,
    ) -> None: ...

    def fail_analysis(
        self,
        track_file_id: UUID,
        error_code: AnalysisErrorCode,
        error_message: str,
        max_attempts: int,
        base_delay: timedelta,
        event: AnalysisStatusEvent,
        audio_hash: str | None,
    ) -> None: ...

    def recover_stuck_analyses(self, max_attempts: int) -> int: ...

    def claim_due_retries(
        self,
        batch_size: int,
        claim_timeout: timedelta,
    ) -> list[RetryTask]: ...

    def release_retry_claim(
        self,
        track_file_id: UUID,
    ) -> None: ...

    def schedule_missing_analyses(
        self,
        batch_size: int,
        analysis_profile: str,
        analyzer_version: str,
    ) -> int:
        ...