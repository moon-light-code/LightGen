package com.lightgen.app.shell;

interface ILightGenShellService {
    String exec(String command);
    int forceStopPackage(String packageName);
    String readTelemetrySnapshot();
    int setRefreshRateLock(int hz);
    int setApplicationHidden(String packageName, boolean hidden);
    int applyOverlayTouchBypass();
    void destroy();
}
