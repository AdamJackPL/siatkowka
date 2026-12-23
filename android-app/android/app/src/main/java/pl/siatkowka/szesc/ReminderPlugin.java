package pl.siatkowka.szesc;

import android.Manifest;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import com.getcapacitor.annotation.Permission;
import com.getcapacitor.annotation.PermissionCallback;

// Przypomnienie o wyzwaniach dnia: jedno powiadomienie o wybranej porze (najwyżej raz dziennie).
// Gra ustawia je przy każdym uruchomieniu i po meczu na najbliższy dzień, w którym jeszcze nie grano.
@CapacitorPlugin(name = "Reminder", permissions = { @Permission(strings = { Manifest.permission.POST_NOTIFICATIONS }, alias = "notify") })
public class ReminderPlugin extends Plugin {
    static final String PREFS = "spike_reminder";

    @PluginMethod
    public void schedule(PluginCall call) {
        long at = call.getLong("at", 0L);
        String title = call.getString("title", "Spike Six");
        String text = call.getString("text", "");
        SharedPreferences p = getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        p.edit().putLong("at", at).putString("title", title).putString("text", text).apply();
        set(getContext(), at);
        call.resolve();
    }

    @PluginMethod
    public void cancel(PluginCall call) {
        getContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putLong("at", 0L).apply();
        set(getContext(), 0L);
        call.resolve();
    }

    @PluginMethod
    public void permission(PluginCall call) {
        if (Build.VERSION.SDK_INT < 33 || getPermissionState("notify") == PermissionState.GRANTED) { ok(call, true); return; }
        requestPermissionForAlias("notify", call, "permCb");
    }

    @PermissionCallback
    private void permCb(PluginCall call) { ok(call, getPermissionState("notify") == PermissionState.GRANTED); }

    private void ok(PluginCall call, boolean g) { JSObject r = new JSObject(); r.put("granted", g); call.resolve(r); }

    static PendingIntent pi(Context c) {
        Intent i = new Intent(c, ReminderReceiver.class).setAction("pl.siatkowka.szesc.REMIND");
        return PendingIntent.getBroadcast(c, 4711, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }

    static void set(Context c, long at) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.cancel(pi(c));
        if (at > System.currentTimeMillis()) am.set(AlarmManager.RTC_WAKEUP, at, pi(c)); // niedokładny alarm – bez specjalnych uprawnień
    }
}
