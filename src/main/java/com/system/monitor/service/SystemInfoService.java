package com.system.monitor.service;

import oshi.SystemInfo;
import oshi.hardware.HardwareAbstractionLayer;
import oshi.software.os.OperatingSystem;

public class SystemInfoService {
    private static final SystemInfo SYSTEM_INFO = new SystemInfo();
    public static final HardwareAbstractionLayer HW = SYSTEM_INFO.getHardware();
    public static final OperatingSystem OS = SYSTEM_INFO.getOperatingSystem();
}