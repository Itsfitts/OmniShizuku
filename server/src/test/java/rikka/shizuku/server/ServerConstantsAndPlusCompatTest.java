package rikka.shizuku.server;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ServerConstantsAndPlusCompatTest {

    @Test
    public void shizukuPlusTransactionCodes_doNotCollideWithNightDog() {
        assertEquals(10001, ServerConstants.BINDER_TRANSACTION_getApplications);
        assertEquals(10002, ServerConstants.BINDER_TRANSACTION_isCustomApiEnabled);
        assertEquals(10003, ServerConstants.BINDER_TRANSACTION_getDhizukuBinder);
        assertEquals(10004, ServerConstants.BINDER_TRANSACTION_getServerPatchVersion);
        assertEquals(10102, ServerConstants.BINDER_TRANSACTION_setNightDogEnabled);
        assertEquals(10103, ServerConstants.BINDER_TRANSACTION_getNightDogEnabled);

        assertNotEquals(
                ServerConstants.BINDER_TRANSACTION_isCustomApiEnabled,
                ServerConstants.BINDER_TRANSACTION_setNightDogEnabled);
        assertNotEquals(
                ServerConstants.BINDER_TRANSACTION_getDhizukuBinder,
                ServerConstants.BINDER_TRANSACTION_getNightDogEnabled);
    }

    @Test
    public void isApiPermission_recognizesStandardAndPlusPermissions() {
        assertTrue(ServerConstants.isApiPermission("moe.shizuku.manager.permission.API_V23"));
        assertTrue(ServerConstants.isApiPermission("af.shizuku.plus.permission.API_V23"));
        assertTrue(ServerConstants.isApiPermission("af.shizuku.manager.permission.API_V23"));
        assertTrue(ServerConstants.isApiPermission("com.krishna.omnishizuku.permission.API_V23"));

        assertFalse(ServerConstants.isApiPermission(null));
        assertFalse(ServerConstants.isApiPermission("android.permission.INTERNET"));
    }

    @Test
    public void requestsAnyApiPermission_handlesNullEmptyAndMixedArrays() {
        assertFalse(ServerConstants.requestsAnyApiPermission(null));
        assertFalse(ServerConstants.requestsAnyApiPermission(new String[0]));
        assertFalse(ServerConstants.requestsAnyApiPermission(new String[]{"android.permission.CAMERA"}));

        assertTrue(ServerConstants.requestsAnyApiPermission(new String[]{
                "android.permission.INTERNET",
                "af.shizuku.plus.permission.API_V23"
        }));
        assertTrue(ServerConstants.requestsAnyApiPermission(new String[]{
                "moe.shizuku.manager.permission.API_V23"
        }));
    }
}
