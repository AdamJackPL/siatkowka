package pl.siatkowka.szesc;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

// pokazuje przypomnienie; po restarcie telefonu ustawia je ponownie
public class ReminderReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent in) {
        SharedPreferences p = c.getSharedPreferences(ReminderPlugin.PREFS, Context.MODE_PRIVATE);
        if (Intent.ACTION_BOOT_COMPLETED.equals(in.getAction())) { ReminderPlugin.set(c, p.getLong("at", 0L)); return; }
        if (p.getLong("at", 0L) == 0L) return;
        p.edit().putLong("at", 0L).apply();
        String ch = "wyzwania";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = c.getSystemService(NotificationManager.class);
            if (nm != null) nm.createNotificationChannel(new NotificationChannel(ch, "Wyzwania dnia", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Intent open = new Intent(c, MainActivity.class).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(c, 4712, open, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        NotificationCompat.Builder b = new NotificationCompat.Builder(c, ch)
            .setSmallIcon(R.drawable.ic_stat_ball)
            .setContentTitle(p.getString("title", "Spike Six"))
            .setContentText(p.getString("text", ""))
            .setStyle(new NotificationCompat.BigTextStyle().bigText(p.getString("text", "")))
            .setContentIntent(pi).setAutoCancel(true);
        try { NotificationManagerCompat.from(c).notify(4711, b.build()); } catch (SecurityException e) { /* brak zgody na powiadomienia */ }
    }
}
