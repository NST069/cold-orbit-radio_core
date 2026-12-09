from enum import StrEnum


class AnalysisErrorCode(StrEnum):
    HASH_MISMATCH = "HASH_MISMATCH"
    S3_DOWNLOAD_FAILED = "S3_DOWNLOAD_FAILED"
    FILE_READ_FAILED = "FILE_READ_FAILED"
    UNSUPPORTED_AUDIO_FORMAT = "UNSUPPORTED_AUDIO_FORMAT"
    AUDIO_ANALYSIS_FAILED = "AUDIO_ANALYSIS_FAILED"
    INTERNAL_ERROR = "INTERNAL_ERROR"
    MAX_ATTEMPTS_EXCEEDED = "MAX_ATTEMPTS_EXCEEDED"

    @property
    def message(self) -> str:
        return ERROR_MESSAGES[self]


ERROR_MESSAGES = {
    AnalysisErrorCode.HASH_MISMATCH:
        "Downloaded audio file SHA-256 does not match expected hash",
    AnalysisErrorCode.S3_DOWNLOAD_FAILED:
        "Failed to download audio file from S3",
    AnalysisErrorCode.FILE_READ_FAILED:
        "Failed to read audio file",
    AnalysisErrorCode.UNSUPPORTED_AUDIO_FORMAT:
        "Audio file format is not supported",
    AnalysisErrorCode.AUDIO_ANALYSIS_FAILED:
        "Audio analysis failed",
    AnalysisErrorCode.INTERNAL_ERROR:
        "Unexpected internal error during audio analysis",
    AnalysisErrorCode.MAX_ATTEMPTS_EXCEEDED:
        "Maximum analysis attempts exceeded",
}