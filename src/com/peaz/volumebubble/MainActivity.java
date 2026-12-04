package com.peaz.volumebubble;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {

    private TextView status;
    private Button permissionButton;
    private Button toggleButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        int pad = Math.round(24 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(pad, pad * 3, pad, pad);

        TextView title = new TextView(this);
        title.setText("Volume Bubble");
        title.setTextSize(26);
        title.setGravity(Gravity.CENTER);

        TextView help = new TextView(this);
        help.setText("A floating button for when your volume keys don't work.\n\n"
                + "Tap the bubble to open the volume panel.\n"
                + "Hold it to mute or unmute.\n"
                + "Drag it anywhere, it sticks to the edge.");
        help.setTextSize(16);
        help.setGravity(Gravity.CENTER);
        help.setPadding(0, pad, 0, pad);

        status = new TextView(this);
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 0, 0, pad / 2);

        permissionButton = new Button(this);
        permissionButton.setText("Allow display over other apps");
        permissionButton.setOnClickListener(v -> startActivity(new Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName()))));

        toggleButton = new Button(this);
        toggleButton.setOnClickListener(v -> {
            if (BubbleService.running) {
                BubbleService.stop(this);
            } else {
                BubbleService.start(this);
            }
            toggleButton.postDelayed(this::refresh, 300);
        });

        root.addView(title);
        root.addView(help);
        root.addView(status);
        root.addView(permissionButton);
        root.addView(toggleButton);
        setContentView(root);

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                        != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[] {"android.permission.POST_NOTIFICATIONS"}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void refresh() {
        boolean allowed = Settings.canDrawOverlays(this);
        permissionButton.setVisibility(allowed ? Button.GONE : Button.VISIBLE);
        toggleButton.setEnabled(allowed);
        toggleButton.setText(BubbleService.running ? "Hide bubble" : "Show bubble");
        if (!allowed) {
            status.setText("Step 1: allow the app to draw over other apps.");
        } else {
            status.setText(BubbleService.running ? "Bubble is on." : "Bubble is off.");
        }
    }
}
