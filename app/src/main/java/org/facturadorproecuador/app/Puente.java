package org.facturadorproecuador.app;

import android.webkit.JavascriptInterface;

/** Lo que la página puede pedirle al teléfono: window.FacProNativo (solo existe dentro de la app). */
public class Puente {

    private final MainActivity app;

    Puente(MainActivity app) {
        this.app = app;
    }

    @JavascriptInterface
    public String version() {
        return BuildConfig.VERSION_NAME;
    }

    @JavascriptInterface
    public String app() {
        return "pedidos";
    }

    // ── Correo y contraseña guardados en el teléfono (cifrados): solo para las páginas de FacturaPro ──
    private boolean paginaNuestra() {
        String u = app.urlActual;
        return u != null && MainActivity.esNuestro(android.net.Uri.parse(u));
    }

    @JavascriptInterface
    public String acceso() {
        return paginaNuestra() ? Boveda.leer(app) : "";
    }

    @JavascriptInterface
    public void guardarAcceso(String usuario, String clave) {
        if (paginaNuestra()) Boveda.guardar(app, usuario, clave);
    }

    @JavascriptInterface
    public void borrarAcceso() {
        Boveda.borrar(app);
    }

    /** Cerró sesión a mano: la próxima vez no entra sola. */
    @JavascriptInterface
    public void marcarSalida() {
        Boveda.marcarSalida(app);
    }

    @JavascriptInterface
    public boolean salio() {
        return Boveda.salio(app);
    }

    @JavascriptInterface
    public void guardarArchivo(String dataUrl, String nombre) {
        app.guardarArchivo(dataUrl, nombre);
    }

    /** Almacenamiento offline durable en el teléfono (sobrevive reinicios sin servidor ni WebView cache). */
    private java.io.File archivoOffline(String clave) {
        String safe = (clave == null ? "default" : clave).replaceAll("[^a-zA-Z0-9._-]", "_");
        if (safe.length() > 80) safe = safe.substring(0, 80);
        java.io.File dir = new java.io.File(app.getFilesDir(), "offline_store");
        if (!dir.exists()) dir.mkdirs();
        return new java.io.File(dir, safe + ".json");
    }

    @JavascriptInterface
    public boolean guardarOffline(String clave, String json) {
        if (!paginaNuestra()) return false;
        try {
            java.io.File f = archivoOffline(clave);
            java.io.File tmp = new java.io.File(f.getParentFile(), f.getName() + ".tmp");
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(tmp)) {
                out.write((json == null ? "" : json).getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.getFD().sync();
            }
            return tmp.renameTo(f);
        } catch (Exception e) {
            return false;
        }
    }

    @JavascriptInterface
    public String leerOffline(String clave) {
        if (!paginaNuestra()) return "";
        try {
            java.io.File f = archivoOffline(clave);
            if (!f.exists()) return "";
            java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[4096];
            try (java.io.FileInputStream in = new java.io.FileInputStream(f)) {
                int n;
                while ((n = in.read(buf)) > 0) baos.write(buf, 0, n);
            }
            return new String(baos.toByteArray(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    @JavascriptInterface
    public boolean borrarOffline(String clave) {
        if (!paginaNuestra()) return false;
        try {
            java.io.File f = archivoOffline(clave);
            return !f.exists() || f.delete();
        } catch (Exception e) {
            return false;
        }
    }

    /** Hace vibrar el teléfono (p. ej. al llegar un pedido nuevo). */
    @JavascriptInterface
    public void vibrar(long ms) {
        try {
            android.os.Vibrator v = (android.os.Vibrator) app.getSystemService(android.content.Context.VIBRATOR_SERVICE);
            if (v != null && v.hasVibrator()) {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                    v.vibrate(android.os.VibrationEffect.createOneShot(ms > 0 ? ms : 500, android.os.VibrationEffect.DEFAULT_AMPLITUDE));
                } else {
                    v.vibrate(ms > 0 ? ms : 500);
                }
            }
        } catch (Exception ignored) {}
    }
}
