package rikka.shizuku.server;

import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.SELinux;
import android.os.SystemProperties;
import android.system.Os;

import androidx.annotation.CallSuper;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

import af.shizuku.common.compat.Android17Compat;
import moe.shizuku.server.IRemoteProcess;
import moe.shizuku.server.IShizukuApplication;
import moe.shizuku.server.IShizukuService;
import moe.shizuku.server.IShizukuServiceConnection;
import rikka.rish.RishConfig;
import rikka.rish.RishService;
import rikka.shizuku.ShizukuApiConstants;
import rikka.shizuku.server.api.RemoteProcessHolder;
import rikka.shizuku.server.util.Logger;
import rikka.shizuku.server.util.OsUtils;
import rikka.shizuku.server.util.UserHandleCompat;

public abstract class Service<
        UserServiceMgr extends UserServiceManager,
        ClientMgr extends ClientManager<ConfigMgr>,
        ConfigMgr extends ConfigManager> extends IShizukuService.Stub {

    private final UserServiceMgr userServiceManager;
    private final ConfigMgr configManager;
    private final ClientMgr clientManager;
    private final RishService rishService;

    protected static final Logger LOGGER = new Logger("Service");

    public Service() {
        RishConfig.init(ShizukuApiConstants.BINDER_DESCRIPTOR, 30000);

        userServiceManager = onCreateUserServiceManager();
        configManager = onCreateConfigManager();
        clientManager = onCreateClientManager();
        rishService = new RishService() {

            @Override
            public void enforceCallingPermission(String func) {
                Service.this.enforceCallingPermission(func);
            }
        };
    }

    public abstract UserServiceMgr onCreateUserServiceManager();

    public abstract ClientMgr onCreateClientManager();

    public abstract ConfigMgr onCreateConfigManager();

    public final UserServiceMgr getUserServiceManager() {
        return userServiceManager;
    }

    public final ClientMgr getClientManager() {
        return clientManager;
    }

    public ConfigMgr getConfigManager() {
        return configManager;
    }

    public boolean checkCallerManagerPermission(String func, int callingUid, int callingPid) {
        return false;
    }

    public final void enforceManagerPermission(String func) {
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();

        if (callingPid == Os.getpid()) {
            return;
        }

        if (checkCallerManagerPermission(func, callingUid, callingPid)) {
            return;
        }

        String msg = "Permission Denial: " + func + " from pid="
                + Binder.getCallingPid()
                + " is not manager ";
        LOGGER.w(msg);
        throw new SecurityException(msg);
    }

    public boolean checkCallerPermission(String func, int callingUid, int callingPid, @Nullable ClientRecord clientRecord) {
        return false;
    }

    public final void enforceCallingPermission(String func) {
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();

        if (callingUid == OsUtils.getUid()) {
            return;
        }

        ClientRecord clientRecord = clientManager.findClient(callingUid, callingPid);

        if (checkCallerPermission(func, callingUid, callingPid, clientRecord)) {
            return;
        }

        if (clientRecord == null) {
            String msg = "Permission Denial: " + func + " from pid="
                    + Binder.getCallingPid()
                    + " is not an attached client";
            LOGGER.w(msg);
            throw new SecurityException(msg);
        }

        if (!clientRecord.allowed) {
            String msg = "Permission Denial: " + func + " from pid="
                    + Binder.getCallingPid()
                    + " requires permission";
            LOGGER.w(msg);
            throw new SecurityException(msg);
        }
    }

    // Identity-keyed (BinderProxy doesn't override equals) and weak, so dead binders drop out.
    private final Map<IBinder, String> descriptorCache = Collections.synchronizedMap(new WeakHashMap<>());

    /** Cached {@link IBinder#getInterfaceDescriptor()}; saves an IPC round-trip per call after the first. */
    protected final String descriptorOf(IBinder binder) throws RemoteException {
        String descriptor = descriptorCache.get(binder);
        if (descriptor == null) {
            descriptor = binder.getInterfaceDescriptor();
            if (descriptor != null) descriptorCache.put(binder, descriptor);
        }
        return descriptor;
    }

    /** Hook for subclasses to control Plus server features (defaults to false for zero overhead). */
    public boolean checkPlusFeatureEnabled(String key) {
        return false;
    }

    /** Hook for subclasses to observe per-app IPC events (activity log). No-op by default. */
    protected void onClientEvent(String packageName, String action) {
    }

    /** System Health & Binder Profiler hook. */
    protected void recordTransactionMetrics(ClientRecord clientRecord, String descriptor, int code, long durationNs) {
        String pkg = clientRecord != null ? clientRecord.packageName : "unknown";
        LOGGER.i("PROFILER: pkg=%s desc=%s code=%d latency_ms=%.2f", pkg, descriptor, code, durationNs / 1000000.0f);
    }

    /** Shadow Binder hook allowing subclasses to intercept system binder calls. */
    protected boolean handleShadowBinderTransaction(IBinder target, int code, Parcel data, Parcel reply, int flags) {
        return false;
    }

    /** Binder Firewall hook checking if a transaction should be blocked. */
    protected boolean isBinderCallBlocked(int uid, String descriptor, int code) {
        return false;
    }

    public final void transactRemote(Parcel data, Parcel reply, int flags) throws RemoteException {
        enforceCallingPermission("transactRemote");

        IBinder targetBinder = data.readStrongBinder();
        if (targetBinder == null) {
            throw new IllegalArgumentException("transactRemote: null target binder");
        }
        int targetCode = data.readInt();
        int targetFlags;

        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();
        ClientRecord clientRecord = clientManager.findClient(callingUid, callingPid);

        boolean isApi13 = (clientRecord != null && clientRecord.apiVersion >= 13)
                || (clientRecord == null && flags == 0 && data.dataAvail() >= 4);

        if (isApi13) {
            targetFlags = data.readInt();
        } else {
            targetFlags = flags;
        }

        boolean logging = checkPlusFeatureEnabled("binder_logging");
        boolean firewall = checkPlusFeatureEnabled("binder_firewall");
        boolean shadow = checkPlusFeatureEnabled("shadow_binder");
        boolean profiler = checkPlusFeatureEnabled("binder_profiler");
        String descriptor = (logging || firewall || shadow || profiler) ? descriptorOf(targetBinder) : null;

        if (logging) {
            LOGGER.i("AIDL: uid=%d pkg=%s descriptor=%s code=%d",
                    callingUid, (clientRecord != null ? clientRecord.packageName : "unknown"),
                    descriptor, targetCode);
        }

        if (firewall && isBinderCallBlocked(callingUid, descriptor, targetCode)) {
            LOGGER.w("Firewall: Blocked transaction %s code %d from uid %d", descriptor, targetCode, callingUid);
            throw new SecurityException("Binder Firewall: Transaction blocked by OmniShizuku policy");
        }

        if (shadow && handleShadowBinderTransaction(targetBinder, targetCode, data, reply, targetFlags)) {
            return;
        }

        Parcel newData = Parcel.obtain();
        try {
            newData.appendFrom(data, data.dataPosition(), data.dataAvail());
        } catch (Throwable tr) {
            LOGGER.w(tr, "appendFrom");
            newData.recycle();
            return;
        }

        long startTime = profiler ? System.nanoTime() : 0L;
        long id = Binder.clearCallingIdentity();
        try {
            targetBinder.transact(targetCode, newData, reply, targetFlags);
        } finally {
            Binder.restoreCallingIdentity(id);
            newData.recycle();
            if (profiler) {
                recordTransactionMetrics(clientRecord, descriptor, targetCode, System.nanoTime() - startTime);
            }
        }
    }

    @Override
    public final int getVersion() {
        enforceCallingPermission("getVersion");
        return ShizukuApiConstants.SERVER_VERSION;
    }

    @Override
    public final int getUid() {
        enforceCallingPermission("getUid");
        return Os.getuid();
    }

    @Override
    public final int checkPermission(String permission) throws RemoteException {
        enforceCallingPermission("checkPermission");
        return Android17Compat.checkPermission(permission, Os.getuid());
    }

    @Override
    public final String getSELinuxContext() {
        enforceCallingPermission("getSELinuxContext");

        try {
            return SELinux.getContext();
        } catch (Throwable tr) {
            throw new IllegalStateException(tr.getMessage());
        }
    }

    @Override
    public final String getSystemProperty(String name, String defaultValue) {
        enforceCallingPermission("getSystemProperty");

        try {
            return SystemProperties.get(name, defaultValue);
        } catch (Throwable tr) {
            throw new IllegalStateException(tr.getMessage());
        }
    }

    @Override
    public final void setSystemProperty(String name, String value) {
        enforceCallingPermission("setSystemProperty");

        try {
            SystemProperties.set(name, value);
        } catch (Throwable tr) {
            throw new IllegalStateException(tr.getMessage());
        }
    }

    @Override
    public final int removeUserService(IShizukuServiceConnection conn, Bundle options) {
        enforceCallingPermission("removeUserService");

        return userServiceManager.removeUserService(conn, options);
    }

    @Override
    public final int addUserService(IShizukuServiceConnection conn, Bundle options) {
        enforceCallingPermission("addUserService");

        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();
        int callingApiVersion;

        ClientRecord clientRecord = clientManager.findClient(callingUid, callingPid);
        if (clientRecord == null) {
            callingApiVersion = ShizukuApiConstants.SERVER_VERSION;
        } else {
            callingApiVersion = clientRecord.apiVersion;
        }
        if (clientRecord != null) {
            onClientEvent(clientRecord.packageName, "Bound user service");
        }
        return userServiceManager.addUserService(conn, options, callingApiVersion);
    }

    @Override
    public void attachUserService(IBinder binder, Bundle options) {
        userServiceManager.attachUserService(binder, options);
    }

    @Override
    public final boolean checkSelfPermission() {
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();

        if (callingUid == OsUtils.getUid()
                || callingPid == OsUtils.getPid()
                || checkCallerManagerPermission("checkSelfPermission", callingUid, callingPid)) {
            return true;
        }

        ClientRecord clientRecord = clientManager.findClient(callingUid, callingPid);
        if (clientRecord != null) {
            return clientRecord.allowed;
        }

        ConfigPackageEntry entry = configManager.find(callingUid);
        return entry != null && entry.isAllowed();
    }

    @Override
    public final void requestPermission(int requestCode) {
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();
        int userId = UserHandleCompat.getUserId(callingUid);

        if (callingUid == OsUtils.getUid()
                || callingPid == OsUtils.getPid()
                || checkCallerManagerPermission("requestPermission", callingUid, callingPid)) {
            return;
        }

        ClientRecord clientRecord = clientManager.requireClient(callingUid, callingPid);
        onClientEvent(clientRecord.packageName, "Requested permission");

        if (clientRecord.allowed) {
            clientRecord.dispatchRequestPermissionResult(requestCode, true);
            return;
        }

        ConfigPackageEntry entry = configManager.find(callingUid);
        if (entry != null && entry.isDenied()) {
            clientRecord.dispatchRequestPermissionResult(requestCode, false);
            return;
        }

        showPermissionConfirmation(requestCode, clientRecord, callingUid, callingPid, userId);
    }

    public abstract void showPermissionConfirmation(
            int requestCode, @NonNull ClientRecord clientRecord, int callingUid, int callingPid, int userId);

    @Override
    public final boolean shouldShowRequestPermissionRationale() {
        int callingUid = Binder.getCallingUid();
        int callingPid = Binder.getCallingPid();

        if (callingUid == OsUtils.getUid() || callingPid == OsUtils.getPid()) {
            return true;
        }

        ConfigPackageEntry entry = configManager.find(callingUid);
        return entry != null && entry.isDenied();
    }

    protected IRemoteProcess newProcessInternal(String[] cmd, String[] env, String dir) {
        enforceCallingPermission("newProcess");

        if (cmd == null || cmd.length == 0) {
            throw new IllegalArgumentException("cmd must not be empty");
        }
        for (String arg : cmd) {
            if (arg == null) {
                throw new IllegalArgumentException("cmd arguments must not be null");
            }
            if (arg.indexOf('\0') != -1) {
                throw new IllegalArgumentException("cmd arguments must not contain null characters");
            }
        }

        LOGGER.d("newProcess: uid=%d, cmd=%s, env=%s, dir=%s", Binder.getCallingUid(), Arrays.toString(cmd), Arrays.toString(env), dir);

        java.lang.Process process;
        try {
            // Core newProcess API; calling permission and cmd arguments are validated above.
            process = Runtime.getRuntime().exec(cmd, env, dir != null ? new File(dir) : null); // mobsf-ignore: command_injection
        } catch (IOException e) {
            LOGGER.w("newProcess: exec failed for %s: %s", Arrays.toString(cmd), e.getMessage());
            return new FailedProcess(e.getMessage());
        }

        boolean detached = false;
        if (env != null) {
            for (String e : env) {
                if ("SHIZUKU_DETACHED=1".equals(e) || "SHIZUKU_DETACH=1".equals(e)) {
                    detached = true;
                    break;
                }
            }
        }
        if (!detached && cmd.length > 0) {
            if ("nohup".equals(cmd[0]) || "setsid".equals(cmd[0])) {
                detached = true;
            }
        }

        ClientRecord clientRecord = clientManager.findClient(Binder.getCallingUid(), Binder.getCallingPid());
        IBinder token = (detached || clientRecord == null) ? null : clientRecord.client.asBinder();

        return new RemoteProcessHolder(process, token);
    }

    @Override
    public IRemoteProcess newProcess(String[] cmd, String[] env, String dir) {
        return newProcessInternal(cmd, env, dir);
    }

    private static final class FailedProcess extends IRemoteProcess.Stub {
        private final byte[] errorBytes;

        FailedProcess(String errorMessage) {
            String msg = errorMessage != null ? errorMessage : "exec failed";
            this.errorBytes = msg.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        }

        @Override
        public android.os.ParcelFileDescriptor getOutputStream() {
            try {
                return android.os.ParcelFileDescriptor.open(
                        new File("/dev/null"), android.os.ParcelFileDescriptor.MODE_WRITE_ONLY);
            } catch (IOException e) {
                return null;
            }
        }

        @Override
        public android.os.ParcelFileDescriptor getInputStream() {
            try {
                return android.os.ParcelFileDescriptor.open(
                        new File("/dev/null"), android.os.ParcelFileDescriptor.MODE_READ_ONLY);
            } catch (IOException e) {
                return null;
            }
        }

        @Override
        public android.os.ParcelFileDescriptor getErrorStream() {
            try {
                android.os.ParcelFileDescriptor[] pipe = android.os.ParcelFileDescriptor.createPipe();
                try (java.io.OutputStream out =
                             new android.os.ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
                    out.write(errorBytes);
                }
                return pipe[0];
            } catch (IOException e) {
                return null;
            }
        }

        @Override public int waitFor() { return 1; }
        @Override public int exitValue() { return 1; }
        @Override public void destroy() {}
        @Override public boolean alive() { return false; }
        @Override public boolean waitForTimeout(long timeout, String unitName) { return true; }
    }

    @CallSuper
    @Override
    public boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
        if (code == ShizukuApiConstants.BINDER_TRANSACTION_transact) {
            data.enforceInterface(ShizukuApiConstants.BINDER_DESCRIPTOR);
            transactRemote(data, reply, flags);
            return true;
        } else if (code == 14 /* attachApplication <= v12 */) {
            data.enforceInterface(ShizukuApiConstants.BINDER_DESCRIPTOR);
            IBinder binder = data.readStrongBinder();
            String packageName = data.readString();
            Bundle args = new Bundle();
            args.putString(ShizukuApiConstants.ATTACH_APPLICATION_PACKAGE_NAME, packageName);
            args.putInt(ShizukuApiConstants.ATTACH_APPLICATION_API_VERSION, -1);
            attachApplication(IShizukuApplication.Stub.asInterface(binder), args);
            reply.writeNoException();
            return true;
        } else if (code == 17 /* compat: shifted attachApplicationV13 from ShizukuPlus-API clients */) {
            data.setDataPosition(0);
            boolean isShizuku = false;
            try {
                data.enforceInterface(ShizukuApiConstants.BINDER_DESCRIPTOR);
                isShizuku = true;
            } catch (SecurityException ignored) {
            }
            if (isShizuku && data.dataAvail() > 0) {
                IBinder binder = data.readStrongBinder();
                Bundle args = data.readInt() != 0 ? Bundle.CREATOR.createFromParcel(data) : null;
                attachApplication(IShizukuApplication.Stub.asInterface(binder), args);
                reply.writeNoException();
                return true;
            }
            data.setDataPosition(0);
        }
        if (rishService.onTransact(code, data, reply, flags)) {
            return true;
        }
        data.setDataPosition(0);
        return super.onTransact(code, data, reply, flags);
    }
}
