package rikka.shizuku.server;

import androidx.annotation.Nullable;

import moe.shizuku.server.BuildConfig;

public class ServerConstants {

    public static final int MANAGER_APP_NOT_FOUND = 50;

    public static final String PERMISSION = "moe.shizuku.manager.permission.API_V23";
    public static final String PERMISSION_PLUS = "af.shizuku.plus.permission.API_V23";
    public static final String PERMISSION_LEGACY_PLUS = "af.shizuku.manager.permission.API_V23";
    public static final String PERMISSION_OMNI = "com.krishna.omnishizuku.permission.API_V23";

    public static final String MANAGER_APPLICATION_ID = BuildConfig.MANAGER_APPLICATION_ID;
    public static final String REQUEST_PERMISSION_ACTION = MANAGER_APPLICATION_ID + ".intent.action.REQUEST_PERMISSION";

    public static final int BINDER_TRANSACTION_getApplications = 10001;
    public static final int BINDER_TRANSACTION_isCustomApiEnabled = 10002;
    public static final int BINDER_TRANSACTION_getDhizukuBinder = 10003;
    public static final int BINDER_TRANSACTION_getServerPatchVersion = 10004;

    // Relocated from 10002/10003 to avoid colliding with ShizukuPlus-API transactions.
    public static final int BINDER_TRANSACTION_setNightDogEnabled = 10102;
    public static final int BINDER_TRANSACTION_getNightDogEnabled = 10103;

    public static boolean isApiPermission(@Nullable String permission) {
        return PERMISSION.equals(permission)
                || PERMISSION_PLUS.equals(permission)
                || PERMISSION_LEGACY_PLUS.equals(permission)
                || PERMISSION_OMNI.equals(permission);
    }

    public static boolean requestsAnyApiPermission(@Nullable String[] requestedPermissions) {
        if (requestedPermissions == null) {
            return false;
        }
        for (String permission : requestedPermissions) {
            if (isApiPermission(permission)) {
                return true;
            }
        }
        return false;
    }
}
