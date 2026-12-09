from typing import Protocol

from cor_analyzer.domain.models.analysis_status_event import (
    AnalysisStatusEvent,
)


class AnalysisStatusPublisher(Protocol):
    def publish(self, event: AnalysisStatusEvent) -> str: ...