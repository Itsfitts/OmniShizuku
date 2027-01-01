package rikka.shizuku.server;

import android.os.IBinder;
import android.os.RemoteException;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import moe.shizuku.server.IShizukuApplication;
import rikka.shizuku.server.util.Logger;

public class ClientManager<ConfigMgr extends ConfigManager> {
    protected static final Logger LOGGER = new Logger("ClientManager");

    private final ConfigMgr configManager;
    // Read on every binder call (findClient), written only on attach / binder death. A
    // synchronizedList was iterated without its lock, so a client attaching or dying on another
    // binder thread could throw ConcurrentModificationException mid-lookup; copy-on-write gives
    // lock-free, always-consistent reads for this read-heavy pattern.
    private final List<ClientRecord> clientRecords = new CopyOnWriteArrayList<>();

    public ClientManager(ConfigMgr configManager) {
        this.configManager = configManager;
    }

    public ConfigMgr getConfigManager() {
        return configManager;
    }

    public List<ClientRecord> getClientRecords() {
        return clientRecords;
    }

    public List<ClientRecord> findClients(int uid) {
        List<ClientRecord> res = new ArrayList<>();
        for (ClientRecord clientRecord : clientRecords) {
            if (clientRecord.uid == uid) {
                res.add(clientRecord);
            }
        }
        return res;
    }

    public ClientRecord findClientExact(int uid, int pid) {
        for (ClientRecord clientRecord : clientRecords) {
            if (clientRecord.pid == pid && clientRecord.uid == uid) {
                return clientRecord;
            }
        }
        return null;
    }

    public ClientRecord findClient(int uid, int pid) {
        ClientRecord exact = findClientExact(uid, pid);
        if (exact != null) {
            return exact;
        }
        if (pid <= 0) {
            for (ClientRecord clientRecord : clientRecords) {
                if (clientRecord.uid == uid) {
                    return clientRecord;
                }
            }
        }
        return null;
    }

    public int getClientCount() {
        return clientRecords.size();
    }

    public ClientRecord requireClient(int callingUid, int callingPid) {
        return requireClient(callingUid, callingPid, false);
    }

    public ClientRecord requireClient(int callingUid, int callingPid, boolean requiresPermission) {
        ClientRecord clientRecord = findClient(callingUid, callingPid);
        if (clientRecord == null) {
            // Delivery-order guard for Android 14 consent race (#387):
            // retry briefly while attachApplication() finishes on another Binder thread.
            final long[] retryDelaysMs = {50L, 100L, 100L, 200L, 200L, 300L, 500L};
            for (long delayMs : retryDelaysMs) {
                try {
                    Thread.sleep(delayMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    break;
                }
                clientRecord = findClient(callingUid, callingPid);
                if (clientRecord != null) {
                    LOGGER.d("requireClient: uid %d pid %d attached after %d ms delay (Android 14 consent race)",
                            callingUid, callingPid, delayMs);
                    break;
                }
            }
        }
        if (clientRecord == null) {
            LOGGER.w("Caller (uid %d, pid %d) is not an attached client", callingUid, callingPid);
            throw new IllegalStateException("Not an attached client");
        }
        if (requiresPermission && !clientRecord.allowed) {
            throw new SecurityException("Caller has no permission");
        }
        return clientRecord;
    }

    public ClientRecord addClient(int uid, int pid, IShizukuApplication client, String packageName, int apiVersion) {
        ClientRecord clientRecord = new ClientRecord(uid, pid, client, packageName, apiVersion);

        ConfigPackageEntry entry = configManager.find(uid);
        if (entry != null && entry.isAllowed()) {
            clientRecord.allowed = true;
        }

        IBinder binder = client.asBinder();
        IBinder.DeathRecipient deathRecipient = () -> clientRecords.remove(clientRecord);
        try {
            binder.linkToDeath(deathRecipient, 0);
        } catch (RemoteException e) {
            LOGGER.w(e, "addClient: linkToDeath failed");
            return null;
        }

        clientRecords.add(clientRecord);
        return clientRecord;
    }

    public void remove(String packageName) {
        synchronized (this) {
            clientRecords.removeIf(clientRecord -> clientRecord.packageName.equals(packageName));
        }
    }
}


