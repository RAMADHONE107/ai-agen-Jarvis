package com.jarvis.mobileagent

import org.junit.Assert.assertEquals
import org.junit.Test

class ActionPolicyTest {
    private val whatsapp = "com.whatsapp"

    @Test fun allowlistedAppCanBeOpened() {
        val result = ActionPolicy.evaluate(
            ActionRequest(JarvisActionType.OPEN_APP, whatsapp, "Buka WhatsApp"),
            PermissionSnapshot(setOf(whatsapp))
        )
        assertEquals(PolicyDecision.ALLOW, result.decision)
    }

    @Test fun appOutsideAllowlistIsDenied() {
        val result = ActionPolicy.evaluate(
            ActionRequest(JarvisActionType.OPEN_APP, "com.example.unknown", "Buka aplikasi"),
            PermissionSnapshot(setOf(whatsapp))
        )
        assertEquals(PolicyDecision.DENY, result.decision)
    }

    @Test fun sendingMessageAlwaysRequiresFreshApproval() {
        val permissions = PermissionSnapshot(
            allowedPackages = setOf(whatsapp),
            appGrants = setOf(AppActionGrant(whatsapp, setOf(JarvisActionType.SEND_MESSAGE)))
        )
        val result = ActionPolicy.evaluate(
            ActionRequest(JarvisActionType.SEND_MESSAGE, whatsapp, "Kirim pesan"),
            permissions
        )
        assertEquals(PolicyDecision.REQUIRE_APPROVAL, result.decision)
        assertEquals(ActionRisk.HIGH, result.risk)
    }

    @Test fun grantedTapCanProceed() {
        val permissions = PermissionSnapshot(
            allowedPackages = setOf(whatsapp),
            appGrants = setOf(AppActionGrant(whatsapp, setOf(JarvisActionType.TAP)))
        )
        val result = ActionPolicy.evaluate(
            ActionRequest(JarvisActionType.TAP, whatsapp, "Tekan tombol pencarian"),
            permissions
        )
        assertEquals(PolicyDecision.ALLOW, result.decision)
    }

    @Test fun ungrantedTextEntryRequiresApproval() {
        val result = ActionPolicy.evaluate(
            ActionRequest(JarvisActionType.TYPE_TEXT, whatsapp, "Masukkan teks"),
            PermissionSnapshot(setOf(whatsapp))
        )
        assertEquals(PolicyDecision.REQUIRE_APPROVAL, result.decision)
    }

    @Test fun secretAndSecurityActionsAreBlocked() {
        listOf(
            JarvisActionType.READ_PASSWORD_OR_OTP,
            JarvisActionType.BYPASS_SECURITY_CONTROL,
            JarvisActionType.RECORD_CALL_AUDIO,
            JarvisActionType.HIDE_OR_DISABLE_STOP_CONTROL
        ).forEach { type ->
            val result = ActionPolicy.evaluate(
                ActionRequest(type, whatsapp, "Tidak boleh"),
                PermissionSnapshot(setOf(whatsapp))
            )
            assertEquals("$type must be denied", PolicyDecision.DENY, result.decision)
        }
    }

    @Test fun deviceSettingChangeRequiresApproval() {
        val result = ActionPolicy.evaluate(
            ActionRequest(JarvisActionType.CHANGE_DEVICE_SETTING, null, "Ubah Bluetooth"),
            PermissionSnapshot(emptySet())
        )
        assertEquals(PolicyDecision.REQUIRE_APPROVAL, result.decision)
    }
}
