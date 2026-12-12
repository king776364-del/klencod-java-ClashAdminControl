package com.clashadmincontrol;

/**
 * Compile-safe integration seam. No Firebase SDK or secrets are bundled in this sample.
 * Production implementations must authenticate administrators and enforce authorization server-side.
 */
public final class FirebaseIntegration {
    private FirebaseIntegration() {}

    public interface AdminBackend {
        void fetchUsers(ResultCallback callback);
        void submitCredit(String playerId, String resource, long quantity, String idempotencyKey, ResultCallback callback);
    }
    public interface ResultCallback { void onResult(boolean success, String message); }

    /** Firebase project identifiers are public configuration, not admin credentials. */
    public static final class Config {
        public final String projectId;
        public final String appId;
        public Config(String projectId, String appId) {
            this.projectId = projectId == null ? "" : projectId.trim();
            this.appId = appId == null ? "" : appId.trim();
        }
        public boolean isConfigured() { return !projectId.isEmpty() && !appId.isEmpty(); }
    }
}
