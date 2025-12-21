package com.system.monitor.service;

import java.util.List;
import oshi.hardware.GlobalMemory;
import oshi.hardware.PhysicalMemory;

public class MemoryService {

    private final GlobalMemory mem = SystemInfoService.HW.getMemory();

    public long getTotal() {
        return mem.getTotal();
    }

    public long getAvailable() {
        return mem.getAvailable();
    }

    public long getUsed() {
        return mem.getTotal() - mem.getAvailable();
    }

    public double getUsedPercent() {
        return (double) getUsed() / getTotal() * 100.0;
    }

    public long getCommittedUsed() {
        return mem.getVirtualMemory().getVirtualInUse();
    }

    public long getCommittedLimit() {
        return mem.getVirtualMemory().getVirtualMax();
    }

    public long getCached() {
        return mem.getAvailable();
    }

    public long getRamSpeedMHz() {
        List<PhysicalMemory> pm = mem.getPhysicalMemory();
        if (pm.isEmpty())
            return 0;
        return pm.get(0).getClockSpeed()/1000000;
    }

    public String getSlotsUsed() {
        List<PhysicalMemory> pm = mem.getPhysicalMemory();
        return pm.size() + " of " + pm.size();
    }

    public long getHardwareReserved() {
        long physical = mem.getTotal();
        long sum = mem.getPhysicalMemory().stream().mapToLong(PhysicalMemory::getCapacity).sum();
        return sum - physical;
    }
}