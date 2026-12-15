from cor_analyzer.domain.enums.analysis_error_code import (
    AnalysisErrorCode,
)


class AnalysisError(Exception):
    def __init__(
        self,
        code: AnalysisErrorCode,
        details: str | None = None,
    ) -> None:
        self.code = code
        self.details = details

        message = code.message
        if details:
            message = f"{message}: {details}"

        super().__init__(message)