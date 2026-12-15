from cor_analyzer.domain.ports.analysis_repository import AnalysisRepository


class ScheduleMissingAnalyses:
    def __init__(
        self,
        repository: AnalysisRepository,
        analysis_profile: str,
        analyzer_version: str,
    ) -> None:
        self._repository = repository
        self._analysis_profile = analysis_profile
        self._analyzer_version = analyzer_version

    def execute(self, batch_size: int) -> int:
        return self._repository.schedule_missing_analyses(
            batch_size=batch_size,
            analysis_profile=self._analysis_profile,
            analyzer_version=self._analyzer_version,
        )