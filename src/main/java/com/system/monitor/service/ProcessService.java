package com.system.monitor.service;

import oshi.software.os.OSProcess;
import oshi.software.os.OperatingSystem;

import java.util.*;

public class ProcessService {

    private final OperatingSystem os = SystemInfoService.OS;
    private final Map<Integer, OSProcess> prevSnapshot = new HashMap<>();

    public List<OSProcess> getAllProcesses() {
        return os.getProcesses();
    }

    public double getCpuPercent(OSProcess now) {
        OSProcess old = prevSnapshot.get(now.getProcessID());
        prevSnapshot.put(now.getProcessID(), now);

        if (old == null)
            return 0;

        double load = now.getProcessCpuLoadBetweenTicks(old);
        if (load < 0)
            return 0;

        int logicalCores = new CpuService().getLogicalProcessors();
        return load * 100 / logicalCores;
    }

    public boolean killProcess(int pid) {
        try {
            if (System.getProperty("os.name").toLowerCase().contains("win")) {
                return new ProcessBuilder("taskkill", "/PID", String.valueOf(pid), "/F")
                        .start().waitFor() == 0;
            } else {
                return new ProcessBuilder("kill", "-9", String.valueOf(pid))
                        .start().waitFor() == 0;
            }
        } catch (Exception e) {
            return false;
        }
    }
}