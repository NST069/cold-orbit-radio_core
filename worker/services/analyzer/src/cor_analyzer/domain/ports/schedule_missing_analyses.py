from typing import Protocol


class ScheduleMissingAnalyses(Protocol):

    def execute(self, batch_size: int) -> int: ...