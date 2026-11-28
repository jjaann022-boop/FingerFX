package com.fingerfx.app;

import android.content.Context;
import android.util.AtomicFile;
import java.io.*;
import java.util.Properties;

/** Tiny key/value file that is safe to share between the app and service processes. */
class Store {
    private final AtomicFile file;
    private Properties data;

    Store(Context c, String name) {
        file = new AtomicFile(new File(c.getFilesDir(), name + ".properties"));
        data = read();
    }

    private Properties read() {
        Properties p = new Properties();
        try (InputStream in = file.openRead()) { p.load(in); }
        catch (IOException ignored) { }   // not saved yet: use defaults
        return p;
    }

    private void write() {
        FileOutputStream out = null;
        try {
            out = file.startWrite();
            data.store(out, null);
            file.finishWrite(out);
        } catch (IOException e) {
            if (out != null) file.failWrite(out);
        }
    }

    String get(String k, String def) { return data.getProperty(k, def); }
    boolean getBoolean(String k, boolean def) { return Boolean.parseBoolean(get(k, String.valueOf(def))); }
    int getInt(String k, int def) { return (int) getLong(k, def); }
    long getLong(String k, long def) {
        try { return Long.parseLong(get(k, String.valueOf(def))); }
        catch (NumberFormatException e) { return def; }
    }

    void put(String k, Object v) {
        data = read();
        data.setProperty(k, String.valueOf(v));
        write();
    }

    void copyFrom(Store other) {
        data = (Properties) other.data.clone();
        write();
    }
}
