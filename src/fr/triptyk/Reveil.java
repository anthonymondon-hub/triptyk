package fr.triptyk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Réveillé chaque matin, et après un redémarrage ou un changement d'heure. */
public class Reveil extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        final Context a = c.getApplicationContext();
        if (Jour.ESSAI.equals(i.getAction())) { Jour.recevoirEssai(a); return; }
        if (Jour.MATIN.equals(i.getAction())) {
            long t = System.currentTimeMillis();
            // Si l'appli vient d'être ouverte, « prochain » vise déjà demain : le réveil reçu est celui de la veille.
            long prevu = Jour.prefs(a).getLong("prochain", t);
            while (prevu > t) prevu -= 86400000L;
            Jour.prefs(a).edit().putLong("matinPrevu", prevu).putLong("matinRecu", t).commit();
            if (t - prevu > 600000L && t - prevu < 72000000L) Jour.prefs(a).edit().putBoolean("tardif", true).commit();
        }
        Jour.programmer(a);
        final PendingResult r = goAsync();
        new Thread() { @Override public void run() {
            try {
                Jour.notifier(a);
                // Le triptyque du jour manquait peut-être : on réessaie après le téléchargement.
                if (Trios.actualiser(a)) Jour.notifier(a);
            } finally { r.finish(); }
        } }.start();
    }
}
