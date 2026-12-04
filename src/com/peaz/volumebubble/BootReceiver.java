package com.peaz.volumebubble;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.provider.Settings;

/** Brings the bubble back after a reboot if it was on before. */
public class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) return;
        boolean enabled = context.getSharedPreferences(BubbleService.PREFS, Context.MODE_PRIVATE)
                .getBoolean(BubbleService.KEY_ENABLED, false);
        if (enabled && Settings.canDrawOverlays(context)) {
            BubbleService.start(context);
        }
    }
}
