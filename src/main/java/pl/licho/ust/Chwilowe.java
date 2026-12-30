package pl.licho.ust;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/** Zmiany na chwilę: najpierw odkłada obecne ustawienia do schowka, a przy wyłączeniu oddaje je co do jednego. */
final class Chwilowe {
    private static boolean trwa;
    private Chwilowe() { }

    static void ustaw(boolean wl, Opcja.Schowek s, Runnable zmiany, Modul... dotyczy) {
        if (trwa) return;
        trwa = true;
        try {
            if (!s.v.isEmpty()) {
                try { JsonObject o = JsonParser.parseString(s.v).getAsJsonObject(); for (Modul m : dotyczy) if (o.get(m.id) instanceof JsonObject j) Konfig.doModulu(m, j); } catch (RuntimeException ignored) { }
                s.v = "";
            }
            if (wl) {
                JsonObject o = new JsonObject();
                for (Modul m : dotyczy) o.add(m.id, Konfig.zModulu(m));
                s.v = o.toString();
                zmiany.run();
            }
            for (Modul m : dotyczy) m.poZmianie.run();
        } finally { trwa = false; }
    }
}
