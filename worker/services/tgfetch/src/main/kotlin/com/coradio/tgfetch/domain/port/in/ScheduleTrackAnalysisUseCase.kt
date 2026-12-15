package com.coradio.tgfetch.domain.port.`in`

import com.coradio.tgfetch.domain.model.AnalyzeTrackPayload

interface ScheduleTrackAnalysisUseCase {
    fun execute(payload: AnalyzeTrackPayload)
}