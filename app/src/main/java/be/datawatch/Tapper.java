package be.datawatch;

import android.accessibilityservice.AccessibilityService;
import android.app.*;
import android.content.*;
import android.os.*;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.List;

/** Opent Modi en routines, zoekt de routine en tikt op Starten of Stoppen. */
public class Tapper extends AccessibilityService {
    static final String ROUTINE = "Data aan";   // exacte naam van je routine
    static final String PKG = "com.samsung.android.app.routines";
    static Tapper instance;
    final Handler handler = new Handler(Looper.getMainLooper());
    int tries;

    @Override protected void onServiceConnected() {
        instance = this;
        notifyState(this);
        if (getSharedPreferences("s", 0).getBoolean("pending", false)) toggle();
    }
    @Override public boolean onUnbind(Intent i) { instance = null; return false; }
    @Override public void onAccessibilityEvent(AccessibilityEvent e) {}
    @Override public void onInterrupt() {}

    void toggle() {
        getSharedPreferences("s", 0).edit().putBoolean("pending", false).apply();
        handler.removeCallbacksAndMessages(null);
        tries = 0;
        try {
            startActivity(new Intent("com.samsung.android.app.routines.action.LAUNCH_MODE_SETTING_MAIN")
                .setPackage(PKG).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        } catch (Exception e) { say("Routines openen mislukt"); return; }
        handler.postDelayed(this::step, 900);
    }

    void step() {
        if (++tries > 20) { say("\"" + ROUTINE + "\" niet gevonden"); return; }
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root != null && PKG.contentEquals(root.getPackageName())) {
            AccessibilityNodeInfo name = byId(root, "routine_name_text_view");
            AccessibilityNodeInfo button = byId(root, "turn_on_off_button");
            if (name != null && button != null) {
                if (ROUTINE.contentEquals(name.getText())) {
                    boolean wasOff = "Starten".contentEquals(button.getText());
                    if (button.performAction(AccessibilityNodeInfo.ACTION_CLICK)) {
                        getSharedPreferences("s", 0).edit().putBoolean("on", wasOff).apply();
                        notifyState(this);
                        DataComplication.refresh(this);
                        say(wasOff ? "Data aan" : "Data uit");
                        handler.postDelayed(() -> performGlobalAction(GLOBAL_ACTION_HOME), 900);
                        return;
                    }
                } else performGlobalAction(GLOBAL_ACTION_BACK);
            } else if (!click(root, ROUTINE) && !click(root, "Routines")) {
                scroll(root);
            }
        }
        handler.postDelayed(this::step, 600);
    }

    AccessibilityNodeInfo byId(AccessibilityNodeInfo root, String id) {
        List<AccessibilityNodeInfo> l = root.findAccessibilityNodeInfosByViewId(PKG + ":id/" + id);
        return l.isEmpty() ? null : l.get(0);
    }
    boolean click(AccessibilityNodeInfo root, String text) {
        for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByText(text)) {
            if (n.getText() == null || !text.contentEquals(n.getText())) continue;
            for (AccessibilityNodeInfo p = n; p != null; p = p.getParent())
                if (p.isClickable()) return p.performAction(AccessibilityNodeInfo.ACTION_CLICK);
        }
        return false;
    }
    boolean scroll(AccessibilityNodeInfo n) {
        if (n == null) return false;
        if (n.isScrollable() && n.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)) return true;
        for (int i = 0; i < n.getChildCount(); i++) if (scroll(n.getChild(i))) return true;
        return false;
    }
    void say(String s) { Toast.makeText(this, s, Toast.LENGTH_SHORT).show(); }

    static void notifyState(Context c) {
        NotificationManager m = c.getSystemService(NotificationManager.class);
        NotificationChannel ch = new NotificationChannel("knop", "Data-knop", NotificationManager.IMPORTANCE_DEFAULT);
        ch.setSound(null, null);
        ch.enableVibration(false);
        m.createNotificationChannel(ch);
        boolean on = c.getSharedPreferences("s", 0).getBoolean("on", false);
        PendingIntent tap = PendingIntent.getActivity(c, 0,
            new Intent(c, Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE);
        m.notify(1, new Notification.Builder(c, "knop")
            .setSmallIcon(R.drawable.ic_data)
            .setContentTitle(on ? "Data: AAN" : "Data: UIT")
            .setLocalOnly(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(tap)
            .addAction(new Notification.Action.Builder(null, on ? "Zet uit" : "Zet aan", tap).build())
            .build());
    }
}
