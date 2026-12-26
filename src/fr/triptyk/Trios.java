package fr.triptyk;

import android.content.Context;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import org.json.JSONArray;
import org.json.JSONException;

/** Les triptyques : ceux livrés avec l'appli, puis la dernière version publiée dans le dépôt. */
final class Trios {
    private static final String SOURCE = "https://raw.githubusercontent.com/anthonymondon-hub/triptyk/main/assets/trios.json";
    private static final long DELAI = 6 * 3600000L;
    private static final int MAX = 20000000;
    private Trios() {}

    static synchronized String lire(Context c) {
        try {
            File f = new File(c.getFilesDir(), "trios.json");
            String livre = texte(c.getAssets().open("trios.json"));
            if (!f.exists()) return livre;
            String recu = texte(new FileInputStream(f));
            // Une mise à jour de l'appli peut apporter plus de triptyques que le fichier reçu.
            return new JSONArray(recu).length() >= new JSONArray(livre).length() ? recu : livre;
        } catch (IOException e) { return "[]"; } catch (JSONException e) { return "[]"; }
    }

    /** À appeler hors du fil principal. Vrai si de nouveaux textes ont été reçus. */
    static boolean actualiser(Context c) {
        if (System.currentTimeMillis() - Jour.prefs(c).getLong("lu", 0) < DELAI) return false;
        HttpURLConnection h = null;
        try {
            h = (HttpURLConnection) new URL(SOURCE).openConnection();
            h.setConnectTimeout(4000);
            h.setReadTimeout(4000);
            if (h.getResponseCode() != 200) return false;
            String neuf = texte(h.getInputStream()), ancien = lire(c);
            JSONArray a = new JSONArray(neuf);
            for (int i = 0; i < a.length(); i++)
                for (String k : new String[]{"m", "p", "h"}) a.getJSONObject(i).getJSONObject(k).getString("n");
            if (a.length() < new JSONArray(ancien).length()) return false;
            Jour.prefs(c).edit().putLong("lu", System.currentTimeMillis()).apply();
            if (neuf.equals(ancien)) return false;
            ecrire(c, neuf);
            return true;
        } catch (IOException e) { return false; } catch (JSONException e) { return false; }
        finally { if (h != null) h.disconnect(); }
    }

    private static synchronized void ecrire(Context c, String s) throws IOException {
        File t = new File(c.getFilesDir(), "trios.tmp");
        FileOutputStream o = new FileOutputStream(t);
        try { o.write(s.getBytes("UTF-8")); } finally { o.close(); }
        if (!t.renameTo(new File(c.getFilesDir(), "trios.json"))) throw new IOException();
    }

    private static String texte(InputStream i) throws IOException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            byte[] b = new byte[16384];
            int n;
            while ((n = i.read(b)) > 0) { o.write(b, 0, n); if (o.size() > MAX) throw new IOException(); }
            return o.toString("UTF-8");
        } finally { i.close(); }
    }
}
