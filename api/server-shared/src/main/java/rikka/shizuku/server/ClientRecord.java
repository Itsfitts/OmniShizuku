package rikka.shizuku.server;

import static rikka.shizuku.ShizukuApiConstants.REQUEST_PERMISSION_REPLY_ALLOWED;

import android.os.Bundle;

import af.shizuku.common.util.UserHandleCompat;
import moe.shizuku.server.IShizukuApplication;
import rikka.hidden.compat.DeviceIdleControllerApis;
import rikka.shizuku.server.util.HandlerUtil;
import rikka.shizuku.server.util.Logger;

public class ClientRecord {

    protected static final Logger LOGGER = new Logger("ClientRecord");

    public final int uid;
    public final int pid;
    public final IShizukuApplication client;
    public final String packageName;
    public final int apiVersion;
    public boolean allowed;

    public ClientRecord(int uid, int pid, IShizukuApplication client, String packageName, int apiVersion) {
        this.uid = uid;
        this.pid = pid;
        this.client = client;
        this.packageName = packageName;
        this.allowed = false;
        this.apiVersion = apiVersion;
    }

    public void dispatchRequestPermissionResult(int requestCode, boolean allowed) {
        Bundle reply = new Bundle();
        reply.putBoolean(REQUEST_PERMISSION_REPLY_ALLOWED, allowed);
        try {
            // Guards against Android's Cached Apps Freezer (12+) dropping the oneway callback
            // right after the user taps Allow/Deny while the requesting app is backgrounded.
            DeviceIdleControllerApis.addPowerSaveTempWhitelistApp(packageName, 30 * 1000,
                    UserHandleCompat.getUserId(uid), 316/* PowerExemptionManager#REASON_SHELL */, "shell");
        } catch (Throwable e) {
            LOGGER.w(e, "Failed to add %s to power save temp whitelist before dispatchRequestPermissionResult", packageName);
        }
        try {
            client.dispatchRequestPermissionResult(requestCode, reply);
        } catch (Throwable e) {
            LOGGER.w(e, "dispatchRequestPermissionResult failed for client (uid=%d, pid=%d, package=%s), scheduling retry", uid, pid, packageName);
            scheduleBackoffRetry(requestCode, reply, 0);
        }
    }

    // Mirrors UserServiceRecord.RETRY_DELAYS_MS for aggressive OEM background freezers.
    private static final long[] RETRY_DELAYS_MS = {300, 1000, 3000, 9000};

    private void scheduleBackoffRetry(int requestCode, Bundle reply, int attempt) {
        HandlerUtil.getMainHandler().postDelayed(() -> {
            try {
                client.dispatchRequestPermissionResult(requestCode, reply);
            } catch (Throwable retryError) {
                if (attempt + 1 < RETRY_DELAYS_MS.length) {
                    LOGGER.w(retryError, "Retry %d failed for client (uid=%d, pid=%d, package=%s), scheduling next retry", attempt + 1, uid, pid, packageName);
                    scheduleBackoffRetry(requestCode, reply, attempt + 1);
                } else {
                    LOGGER.w(retryError, "All backoff retries failed for client (uid=%d, pid=%d, package=%s)", uid, pid, packageName);
                }
            }
        }, RETRY_DELAYS_MS[attempt]);
    }
}
