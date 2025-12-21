package com.system.monitor.service;

import java.util.List;
import oshi.hardware.HWDiskStore;
import oshi.software.os.OSFileStore;

public class DiskService {

    private final List<HWDiskStore> disks = SystemInfoService.HW.getDiskStores();
    private final List<OSFileStore> stores = SystemInfoService.OS.getFileSystem().getFileStores();

    private HWDiskStore getDisk() {
        if (disks.isEmpty())
            return null;
        return disks.get(0);
    }

    private OSFileStore getStore() {
        if (stores.isEmpty())
            return null;
        return stores.get(0);
    }

    public long getCapacityBytes() {
        HWDiskStore d = getDisk();
        return d == null ? 0 : d.getSize();
    }

    public long getFormattedBytes() {
        OSFileStore fs = getStore();
        return fs == null ? 0 : fs.getTotalSpace();
    }

    public String getDiskType() {
        HWDiskStore d = getDisk();
        if (d == null)
            return "Unknown";

        String model = d.getModel();
        return model;
    }

    public boolean isSystemDisk() {
        OSFileStore fs = getStore();
        if (fs == null)
            return false;

        String systemDrive = System.getenv("SystemDrive");
        return fs.getMount().substring(0, 2).equalsIgnoreCase(systemDrive);
    }

    public boolean isPageFileHere() {
        OSFileStore fs = getStore();
        if (fs == null)
            return false;

        String pageVolume = System.getenv("SystemDrive");
        return fs.getMount().startsWith(pageVolume);
    }

    private long preTT = -1;
    private long preTS = -1;

    public int getActiveTime() {
        HWDiskStore d = getDisk();
        if (d == null)
            return 0;

        d.updateAttributes();
        long curTT = d.getTransferTime();
        long curTS = d.getTimeStamp();

        if (preTT < 0) {
            preTT = curTT;
            preTS = curTS;
            return 0;
        }

        long deltaTT = curTT - preTT;
        long deltaTS = curTS - preTS;

        preTT = curTT;
        preTS = curTS;
        return (int) ((deltaTT * 100) / deltaTS);
    }

    private long prevTransfers = 0;
    private long prevTransferTime = 0;

    public double getResponseTimeMs() {
        HWDiskStore d = getDisk();
        if (d == null)
            return 0;

        d.updateAttributes();
        long curTransfers = d.getReads() + d.getWrites();
        long curTransferTime = d.getTransferTime();

        long deltaTransfers = curTransfers - prevTransfers;
        long deltaTime = curTransferTime - prevTransferTime;

        if (deltaTransfers <= 0)
            return 0;

        double rt = deltaTime * 1.0 / deltaTransfers;
        prevTransfers = curTransfers;
        prevTransferTime = curTransferTime;

        return rt;
    }

    private long prevRead = -1;
    private long prevReadTime = System.currentTimeMillis();

    public double getReadSpeedBytes() {
        HWDiskStore d = getDisk();
        if (d == null)
            return 0;

        d.updateAttributes();
        long cur = d.getReadBytes();
        long now = System.currentTimeMillis();

        if (prevRead < 0) {
            prevRead = cur;
            prevReadTime = now;
            return 0;
        }

        double speed = (cur - prevRead) * 1000.0 / (now - prevReadTime);
        prevRead = cur;
        prevReadTime = now;

        return Math.max(speed, 0);
    }

    private long prevWrite = -1;
    private long prevWriteTime = System.currentTimeMillis();

    public double getWriteSpeedBytes() {
        HWDiskStore d = getDisk();
        if (d == null)
            return 0;

        d.updateAttributes();
        long cur = d.getWriteBytes();
        long now = System.currentTimeMillis();

        if (prevWrite < 0) {
            prevWrite = cur;
            prevWriteTime = now;
            return 0;
        }

        double speed = (cur - prevWrite) * 1000.0 / (now - prevWriteTime);

        prevWrite = cur;
        prevWriteTime = now;

        return Math.max(speed, 0);
    }
}