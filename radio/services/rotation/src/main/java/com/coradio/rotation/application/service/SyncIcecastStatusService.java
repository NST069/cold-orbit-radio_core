package com.coradio.rotation.application.service;

import com.coradio.rotation.domain.context.RadioInfoStateContext;
import com.coradio.rotation.domain.port.in.SyncIcecastStatusUseCase;
import com.coradio.rotation.domain.port.out.icecast.IcecastClientPort;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class SyncIcecastStatusService implements SyncIcecastStatusUseCase {

    private final IcecastClientPort icecastClientPort;

    private final RadioInfoStateContext radioInfoStateContext;

    @Override
    public void sync() {
        radioInfoStateContext.setStationInfo(icecastClientPort.fetchStationInfo());
    }

}
