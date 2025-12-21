package com.system.monitor.service;

import oshi.hardware.NetworkIF;
import java.util.List;

public class WifiService {

    private final List<NetworkIF> nets = SystemInfoService.HW.getNetworkIFs();

    public NetworkIF getPrimary() {
        if (nets.isEmpty()) return null;

        for (NetworkIF nif : nets) {
            nif.updateAttributes();
            if (nif.getIfType() == 71 && nif.getSpeed() > 0 && nif.getIPv4addr().length > 0) {
                return nif;
            }
        }
        return nets.get(0);
    }

    private long prevRx = -1;
    private long prevTx = -1;
    private long prevTime = System.currentTimeMillis();

    public long[] getSpeedBytesPerSec() {
        NetworkIF nif = getPrimary();
        if (nif == null) return new long[] { 0, 0 };

        nif.updateAttributes();

        long now = System.currentTimeMillis();
        long rx = nif.getBytesRecv();
        long tx = nif.getBytesSent();

        if (prevRx < 0) {
            prevRx = rx;
            prevTx = tx;
            prevTime = now;
            return new long[] { 0, 0 };
        }

        long deltaRx = rx - prevRx;
        long deltaTx = tx - prevTx;
        long deltaT = now - prevTime;

        prevRx = rx;
        prevTx = tx;
        prevTime = now;

        if(deltaRx < 0 || deltaTx < 0)
            return new long[] { 0, 0 };

        long rxs = deltaRx * 1000 / deltaT;
        long txs = deltaTx * 1000 / deltaT;

        return new long[] { rxs, txs };
    }
}
