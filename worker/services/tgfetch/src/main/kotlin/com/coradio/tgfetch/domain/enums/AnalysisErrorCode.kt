package com.coradio.tgfetch.domain.enums

enum class AnalysisErrorCode {
    HASH_MISMATCH,
    S3_DOWNLOAD_FAILED,
    FILE_READ_FAILED,
    UNSUPPORTED_AUDIO_FORMAT,
    AUDIO_ANALYSIS_FAILED,
    INTERNAL_ERROR,
    MAX_ATTEMPTS_EXCEEDED
}