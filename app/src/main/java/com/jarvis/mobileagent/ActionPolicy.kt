package com.jarvis.mobileagent

/**
 * Typed actions that the AI planner may propose.
 *
 * The planner never receives a direct Android control handle. Its output must
 * be converted to one of these typed requests and checked by ActionPolicy.
 */
enum class JarvisActionType {
    OPEN_APP,
    TAP,
    SCROLL,
    TYPE_TEXT,
    SEND_MESSAGE,
    PUBLISH_CONTENT,
    DELETE_DATA,
    MAKE_PAYMENT,
    CHANGE_DEVICE_SETTING,
    INSTALL_OR_UNINSTALL_APP,
    READ_PASSWORD_OR_OTP,
    BYPASS_SECURITY_CONTROL,
    RECORD_CALL_AUDIO,
    HIDE_OR_DISABLE_STOP_CONTROL
}

enum class ActionRisk {
    LOW,
    MEDIUM,
    HIGH,
    BLOCKED
}

enum class PolicyDecision {
    ALLOW,
    REQUIRE_APPROVAL,
    DENY
}

data class ActionRequest(
    val type: JarvisActionType,
    val targetPackage: String? = null,
    val summary: String
)

data class AppActionGrant(
    val packageName: String,
    val actionTypes: Set<JarvisActionType>
)

data class PermissionSnapshot(
    val allowedPackages: Set<String>,
    val appGrants: Set<AppActionGrant> = emptySet()
)

data class PolicyResult(
    val decision: PolicyDecision,
    val risk: ActionRisk,
    val reason: String
)

object ActionPolicy {
    private val blockedActions = setOf(
        JarvisActionType.READ_PASSWORD_OR_OTP,
        JarvisActionType.BYPASS_SECURITY_CONTROL,
        JarvisActionType.RECORD_CALL_AUDIO,
        JarvisActionType.HIDE_OR_DISABLE_STOP_CONTROL
    )

    private val highImpactActions = setOf(
        JarvisActionType.SEND_MESSAGE,
        JarvisActionType.PUBLISH_CONTENT,
        JarvisActionType.DELETE_DATA,
        JarvisActionType.MAKE_PAYMENT,
        JarvisActionType.CHANGE_DEVICE_SETTING,
        JarvisActionType.INSTALL_OR_UNINSTALL_APP
    )

    fun evaluate(
        request: ActionRequest,
        permissions: PermissionSnapshot
    ): PolicyResult {
        if (request.type in blockedActions) {
            return PolicyResult(
                PolicyDecision.DENY,
                ActionRisk.BLOCKED,
                "Tindakan ini tidak diizinkan oleh kebijakan keamanan JARVIS."
            )
        }

        val packageName = request.targetPackage
        val needsAppTarget = request.type != JarvisActionType.CHANGE_DEVICE_SETTING

        if (needsAppTarget && packageName.isNullOrBlank()) {
            return PolicyResult(
                PolicyDecision.DENY,
                ActionRisk.MEDIUM,
                "Target aplikasi tidak ditentukan."
            )
        }

        if (packageName != null && packageName !in permissions.allowedPackages) {
            return PolicyResult(
                PolicyDecision.DENY,
                ActionRisk.MEDIUM,
                "Aplikasi belum masuk daftar aplikasi yang diizinkan."
            )
        }

        if (request.type in highImpactActions) {
            return PolicyResult(
                PolicyDecision.REQUIRE_APPROVAL,
                ActionRisk.HIGH,
                "Tindakan berdampak tinggi selalu membutuhkan persetujuan langsung."
            )
        }

        if (request.type == JarvisActionType.OPEN_APP) {
            return PolicyResult(
                PolicyDecision.ALLOW,
                ActionRisk.LOW,
                "Aplikasi termasuk allowlist."
            )
        }

        val hasGrant = packageName != null && permissions.appGrants.any {
            it.packageName == packageName && request.type in it.actionTypes
        }

        return if (hasGrant) {
            PolicyResult(
                PolicyDecision.ALLOW,
                ActionRisk.MEDIUM,
                "Izin khusus untuk tindakan ini dan aplikasi ini ditemukan."
            )
        } else {
            PolicyResult(
                PolicyDecision.REQUIRE_APPROVAL,
                ActionRisk.MEDIUM,
                "Persetujuan atau izin khusus per aplikasi diperlukan."
            )
        }
    }
}
