
from dataclasses import dataclass
from uuid import UUID

from cor_analyzer.domain.enums.analysis_status import AnalysisStatus
from cor_analyzer.domain.enums.analysis_error_code import AnalysisErrorCode


@dataclass(frozen=True)
class AnalysisStatusEvent:
    track_file_id: UUID
    audio_hash: str
    status: AnalysisStatus
    error_code: AnalysisErrorCode | None = None
    error_message: str | None = None
