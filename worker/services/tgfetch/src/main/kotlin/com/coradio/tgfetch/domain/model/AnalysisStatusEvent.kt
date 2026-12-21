package com.coradio.tgfetch.domain.model

import com.coradio.tgfetch.domain.enums.AnalysisErrorCode
import com.coradio.tgfetch.domain.enums.AnalysisStatus
import java.util.UUID

data class AnalysisStatusEvent(
    val trackFileId: UUID,
    val audioHash: String? = null,
    val status: AnalysisStatus,
    val errorCode: AnalysisErrorCode? = null,
    val errorMessage: String? = null
)