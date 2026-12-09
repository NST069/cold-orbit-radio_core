from typing import Protocol

from cor_analyzer.domain.models.retry_task import RetryTask


class AnalysisRequestPublisher(Protocol):

    def publish(self, task: RetryTask) -> None: ...