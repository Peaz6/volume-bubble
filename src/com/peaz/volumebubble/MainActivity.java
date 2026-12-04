package com.peaz.volumebubble;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.widget.FrameLayout;
import android.widget.ImageView;

/** One round button: blue means the bubble is on, grey means off. */
public class MainActivity extends Activity {

    private ImageView toggle;
    private GradientDrawable bg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        float density = getResources().getDisplayMetrics().density;
        int size = Math.round(140 * density);
        int pad = Math.round(40 * density);

        bg = new GradientDrawable();
        bg.setShape(GradientDrawable.OVAL);

        toggle = new ImageView(this);
        toggle.setImageResource(R.drawable.ic_volume);
        toggle.setBackground(bg);
        toggle.setPadding(pad, pad, pad, pad);
        toggle.setElevation(6 * density);
        toggle.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(new Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName())));
                return;
            }
            if (BubbleService.isRunning(this)) {
                BubbleService.stop(this);
            } else {
                BubbleService.start(this);
            }
            toggle.postDelayed(this::refresh, 300);
        });

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xFFF5F5F5);
        root.addView(toggle, new FrameLayout.LayoutParams(size, size, Gravity.CENTER));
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
        bg.setColor(BubbleService.isRunning(this) ? 0xFF2D6CDF : 0xFFB0B0B0);
    }
}
