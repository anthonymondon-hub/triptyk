package fr.triptyk;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.media.AudioAttributes;
import android.os.Build;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Le calendrier de l'appli : le jour 0 est celui de l'installation. */
final class Jour {
    private static final String CANAL = "matin";
    static final String ESSAI = "fr.triptyk.ESSAI", MATIN = "fr.triptyk.MATIN";
    private Jour() {}

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("triptyk", Context.MODE_PRIVATE); }
    static boolean installe(Context c) { return prefs(c).contains("debut"); }
    static int minute(Context c) { return prefs(c).getInt("minute", 360); }

    /** Numéro du jour local, sans heure. */
    static long date(Calendar k) {
        long t = k.getTimeInMillis();
        return (t + k.getTimeZone().getOffset(t)) / 86400000L;
    }

    /** Rang du matin en cours. Il change à l'heure choisie et ne recule jamais. */
    static int rang(Context c) {
        SharedPreferences p = prefs(c);
        Calendar k = Calendar.getInstance();
        int d = (int) (date(k) - p.getLong("debut", date(k)));
        int m = k.get(Calendar.HOUR_OF_DAY) * 60 + k.get(Calendar.MINUTE);
        if (d > 0 && m < minute(c)) d--;
        d = Math.max(Math.max(d, 0), p.getInt("rang", 0));
        p.edit().putInt("rang", d).apply();
        return d;
    }

    static List<String> noms(Context c) {
        List<String> l = new ArrayList<String>();
        try {
            JSONArray a = new JSONArray(Trios.lire(c));
            for (int i = 0; i < a.length(); i++) {
                JSONObject t = a.getJSONObject(i);
                l.add(t.getJSONObject("m").getString("n") + ", " + t.getJSONObject("p").getString("n")
                        + ", " + t.getJSONObject("h").getString("n"));
            }
        } catch (JSONException e) { /* fichier vérifié à la réception */ }
        return l;
    }

    /** Programme le prochain matin. */
    static void programmer(Context c) {
        if (!installe(c)) return;
        Calendar k = Calendar.getInstance();
        int m = minute(c);
        k.set(Calendar.HOUR_OF_DAY, m / 60);
        k.set(Calendar.MINUTE, m % 60);
        k.set(Calendar.SECOND, 0);
        k.set(Calendar.MILLISECOND, 0);
        if (k.getTimeInMillis() <= System.currentTimeMillis()) k.add(Calendar.DAY_OF_YEAR, 1);
        PendingIntent p = PendingIntent.getBroadcast(c, 0, new Intent(c, Reveil.class).setAction(MATIN),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        prefs(c).edit().putLong("prochain", k.getTimeInMillis()).apply();
        AlarmManager a = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        // Si ce téléphone a déjà retenu un réveil, on passe par la voie des réveille-matin, qu'il respecte.
        if (prefs(c).getBoolean("tardif", false)) {
            try {
                a.setAlarmClock(new AlarmManager.AlarmClockInfo(k.getTimeInMillis(), PendingIntent.getActivity(c, 4,
                        new Intent(c, Principale.class), PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)), p);
                return;
            } catch (SecurityException e) { /* on retombe sur le réveil ordinaire */ }
        }
        try {
            a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, k.getTimeInMillis(), p);
        } catch (SecurityException e) {
            a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, k.getTimeInMillis(), p);
        }
    }

    /** Essai : une notification dans une minute, par le même chemin que celle du matin. */
    static void essayer(Context c) {
        long t = System.currentTimeMillis() + 60000;
        prefs(c).edit().putLong("essai", t).putLong("essaiRecu", 0).commit();
        PendingIntent p = PendingIntent.getBroadcast(c, 2, new Intent(c, Reveil.class).setAction(ESSAI),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        AlarmManager a = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        try {
            a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
        } catch (SecurityException e) {
            a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t, p);
        }
    }

    static void recevoirEssai(Context c) {
        long t = System.currentTimeMillis(), prevu = prefs(c).getLong("essai", t);
        prefs(c).edit().putLong("essaiRecu", t).commit();
        if (!permises(c)) return;
        NotificationManager n = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        n.notify(2, constructeur(c, n).setSmallIcon(R.drawable.notif).setContentTitle("Essai de Triptyk")
                .setContentText("Prévue à " + heure(prevu) + ", reçue à " + heure(t)).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(c, 3, new Intent(c, Principale.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE)).build());
    }

    static String heure(long t) { return new java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.FRANCE).format(new java.util.Date(t)); }

    /** Ce que le téléphone a fait des derniers réveils, en clair. */
    static String bilan(Context c) {
        SharedPreferences p = prefs(c);
        StringBuilder s = new StringBuilder();
        long e = p.getLong("essai", 0), r = p.getLong("essaiRecu", 0), m = p.getLong("matinRecu", 0);
        if (e > 0) s.append("Essai prévu à ").append(heure(e)).append(r > 0 ? ", reçu à " + heure(r) + ". " : ", pas encore reçu. ");
        if (m > 0) s.append("Dernier matin prévu à ").append(heure(p.getLong("matinPrevu", m))).append(", reçu à ").append(heure(m)).append(".");
        return s.toString();
    }

    /** Envoie la notification du matin en cours, une seule fois. */
    static synchronized void notifier(Context c) {
        if (!installe(c)) return;
        SharedPreferences p = prefs(c);
        int r = rang(c);
        List<String> noms = noms(c);
        if (r >= noms.size() || p.getInt("notifie", -1) >= r) return;
        NotificationManager n = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (!permises(c)) return;
        Intent i = new Intent(c, Principale.class).putExtra("jour", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent o = PendingIntent.getActivity(c, 1, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b = constructeur(c, n);
        b.setSmallIcon(R.drawable.notif).setContentTitle("Triptyk n° " + (r + 1)).setContentText(noms.get(r))
                .setContentIntent(o).setAutoCancel(true).setVisibility(Notification.VISIBILITY_PUBLIC);
        n.notify(1, b.build());
        p.edit().putInt("notifie", r).apply();
    }

    /** Notifications autorisées ? (méthode d'Android 7, absente de l'API 23) */
    static boolean permises(Context c) {
        try {
            return (Boolean) NotificationManager.class.getMethod("areNotificationsEnabled")
                    .invoke(c.getSystemService(Context.NOTIFICATION_SERVICE));
        } catch (Exception e) { return true; }
    }

    /** Les canaux (Android 8 et plus) passent par réflexion : l'appli se compile avec l'API 23. */
    private static Notification.Builder constructeur(Context c, NotificationManager n) {
        if (Build.VERSION.SDK_INT >= 26) {
            try {
                Class<?> k = Class.forName("android.app.NotificationChannel");
                Object canal = k.getConstructor(String.class, CharSequence.class, int.class)
                        .newInstance(CANAL, "Le triptyque du matin", 3);
                k.getMethod("setSound", Uri.class, AudioAttributes.class).invoke(canal, null, null);
                NotificationManager.class.getMethod("createNotificationChannel", k).invoke(n, canal);
                return Notification.Builder.class.getConstructor(Context.class, String.class).newInstance(c, CANAL);
            } catch (Exception e) { throw new IllegalStateException(e); }
        }
        return new Notification.Builder(c);
    }
}
