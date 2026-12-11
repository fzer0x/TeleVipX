package io.github.fzer0x.televipx.features;

import androidx.annotation.NonNull;

/**
 * Unified lifecycle contract for toggleable TeleVip Xposed feature modules.
 * Implementations install hooks with deterministic explicit IDs in {@link #enable()}
 * and remove them via {@code XposedRuntime.unhookByOwner(getOwnerKey())} in {@link #disable()}.
 */
public interface FeatureModule {

    @NonNull
    String getOwnerKey();

    boolean isEnabled();

    void enable();

    void disable();

    default void syncState(boolean shouldEnable) {
        if (shouldEnable) {
            enable();
        } else {
            disable();
        }
    }
}
