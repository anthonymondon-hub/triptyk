package fr.triptyk;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.util.Calendar;

/** L'unique écran : une page locale (assets/index.html) et un pont vers le calendrier. */
public class Principale extends Activity {
    private static final String NOTIF = "android.permission.POST_NOTIFICATIONS";
    private WebView web;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        web.setBackgroundColor(getResources().getColor(R.color.fond));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setTextZoom(100);
        web.setVerticalScrollBarEnabled(false);
        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @SuppressWarnings("deprecation")
            @Override public boolean shouldOverrideUrlLoading(WebView v, String u) {
                if (u.startsWith("file:///android_asset/")) return false;
                if (u.startsWith("https://")) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(u))); }
                    catch (ActivityNotFoundException e) { /* aucun navigateur */ }
                }
                return true;
            }
        });
        web.addJavascriptInterface(new Pont(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
        Jour.programmer(this);
    }

    @Override protected void onNewIntent(Intent i) {
        super.onNewIntent(i);
        setIntent(i);
        if (i.getBooleanExtra("jour", false)) js("location.hash='jour'");
    }
    @Override protected void onResume() { super.onResume(); web.onResume(); js("window.reprise&&reprise()"); actualiser(); }
    @Override protected void onPause() { web.onPause(); super.onPause(); }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
    @Override public void onRequestPermissionsResult(int q, String[] p, int[] r) { Jour.notifier(this); js("window.reprise&&reprise()"); }

    private void js(String s) { web.evaluateJavascript(s, null); }

    private void actualiser() {
        new Thread() { @Override public void run() {
            if (!Trios.actualiser(getApplicationContext())) return;
            runOnUiThread(new Runnable() { @Override public void run() {
                if (!isDestroyed()) js("window.reprise&&reprise(true)");
            } });
        } }.start();
    }

    private void demander() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(NOTIF) != PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{NOTIF}, 1);
        else Jour.notifier(this);
    }

    private final class Pont {
        /** « installé;rang;jour de départ;minute;notifications permises » */
        @JavascriptInterface public String etat() {
            Principale c = Principale.this;
            boolean ok = Jour.permises(c);
            return (Jour.installe(c) ? 1 : 0) + ";" + Jour.rang(c) + ";"
                    + Jour.prefs(c).getLong("debut", 0) + ";" + Jour.minute(c) + ";" + (ok ? 1 : 0);
        }
        @JavascriptInterface public String trios() { return Trios.lire(Principale.this); }
        /** L'appli échappe-t-elle déjà à l'économie de batterie ? */
        @JavascriptInterface public boolean eveillee() {
            return ((android.os.PowerManager) getSystemService(POWER_SERVICE)).isIgnoringBatteryOptimizations(getPackageName());
        }
        @JavascriptInterface public String reveil() { return Jour.bilan(Principale.this); }
        @JavascriptInterface public void tester() { Jour.essayer(Principale.this); }
        /** Demande à Android de ne pas endormir l'appli : sinon, certains téléphones retiennent la notification. */
        @JavascriptInterface public void batterie() {
            runOnUiThread(new Runnable() { @Override public void run() {
                try { startActivity(new Intent("android.settings.REQUEST_IGNORE_BATTERY_OPTIMIZATIONS", Uri.parse("package:" + getPackageName()))); }
                catch (ActivityNotFoundException e) {
                    startActivity(new Intent("android.settings.APPLICATION_DETAILS_SETTINGS", Uri.parse("package:" + getPackageName())));
                }
            } });
        }
        /** Premier lancement, ou changement d'heure. */
        @JavascriptInterface public void heure(int minute) {
            Principale c = Principale.this;
            if (minute < 0 || minute > 1439) return;
            if (Jour.installe(c)) Jour.rang(c);
            android.content.SharedPreferences.Editor e = Jour.prefs(c).edit().putInt("minute", minute);
            if (!Jour.installe(c)) e.putLong("debut", Jour.date(Calendar.getInstance()));
            e.commit();
            Jour.programmer(c);
            runOnUiThread(new Runnable() { @Override public void run() { demander(); } });
        }
        @JavascriptInterface public void paysage(final boolean oui) {
            runOnUiThread(new Runnable() { @Override public void run() {
                setRequestedOrientation(oui ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        : ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            } });
        }
    }
}
