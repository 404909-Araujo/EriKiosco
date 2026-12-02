package org.example.erikiosco.util;

/**
 * Versión del programa que está corriendo. Sale del MANIFEST del .jar (lo pone Maven al empaquetar);
 * cuando se ejecuta desde el IDE no hay manifiesto, así que se muestra "en desarrollo".
 */
public final class VersionApp {

    private VersionApp() {
    }

    public static String version() {
        String v = VersionApp.class.getPackage().getImplementationVersion();
        return v == null || v.isBlank() ? "en desarrollo" : v;
    }
}
