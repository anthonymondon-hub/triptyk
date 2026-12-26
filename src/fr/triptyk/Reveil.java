package fr.triptyk;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Réveillé chaque matin, et après un redémarrage ou un changement d'heure. */
public class Reveil extends BroadcastReceiver {
    @Override public void onReceive(Context c, Intent i) {
        final Context a = c.getApplicationContext();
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
