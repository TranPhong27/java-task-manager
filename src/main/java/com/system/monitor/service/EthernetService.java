package com.system.monitor.service;

import oshi.hardware.NetworkIF;
import java.util.ArrayList;
import java.util.List;

public class EthernetService {

    private final List<NetworkIF> nets = SystemInfoService.HW.getNetworkIFs();

    public List<NetworkIF> getEthernetAdapters() {
        List<NetworkIF> list = new ArrayList<>();
        for (NetworkIF nif : nets) {
            nif.updateAttributes();
            if (nif.getIfType() == 6 && nif.getIPv4addr().length > 0) {
                list.add(nif);
            }
        }
        return list;
    }
}