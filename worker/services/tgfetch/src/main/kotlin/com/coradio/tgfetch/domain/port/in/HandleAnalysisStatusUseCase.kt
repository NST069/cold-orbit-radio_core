package com.coradio.tgfetch.domain.port.`in`

import com.coradio.tgfetch.domain.model.AnalysisStatusEvent

interface HandleAnalysisStatusUseCase {

    fun handle(event: AnalysisStatusEvent)
}