package com.system.monitor.service;

import oshi.hardware.CentralProcessor;
import oshi.software.os.OperatingSystem;

public class CpuService {

    private final CentralProcessor cpu = SystemInfoService.HW.getProcessor();
    private final OperatingSystem os = SystemInfoService.OS;

    private long[] prevTicks = cpu.getSystemCpuLoadTicks();

    public double getCpuLoadPercent() {
        double load = cpu.getSystemCpuLoadBetweenTicks(prevTicks) * 100;
        prevTicks = cpu.getSystemCpuLoadTicks();
        return load;
    }

    private long[][] prevCoreTicks = cpu.getProcessorCpuLoadTicks();

    public double[] getPerCoreLoad() {
        double[] loads = cpu.getProcessorCpuLoadBetweenTicks(prevCoreTicks);
        prevCoreTicks = cpu.getProcessorCpuLoadTicks();
        for (int i = 0; i < loads.length; i++) {
            loads[i] *= 100; 
        }
        return loads;
    }

    public String getCpuName() {
        return cpu.getProcessorIdentifier().getName();
    }

    public int getSockets() {
        return cpu.getPhysicalPackageCount();
    }

    public int getCores() {
        return cpu.getPhysicalProcessorCount();
    }

    public int getLogicalProcessors() {
        return cpu.getLogicalProcessorCount();
    }

    public boolean isVirtualizationEnabled() {
        return cpu.getProcessorIdentifier().isCpu64bit();
    }

    public int getProcessCount() {
        return os.getProcessCount();
    }

    public int getThreadCount() {
        return os.getThreadCount();
    }

    public long getUptimeSeconds() {
        return os.getSystemUptime();
    }
}