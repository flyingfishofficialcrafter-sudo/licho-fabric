package pl.licho.podglad;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.joml.Vector3f;

/** Drugi komplet pamięci efektów. Podgląd w menu ma własne smugi, iskry i ruch broni, więc nie rusza tych z gry. */
final class Stan {
    private final List<Field> pola = new ArrayList<>();
    private final List<Object> inne = new ArrayList<>();

    /** Wszystkie zmienne klasy oprócz wymienionych. */
    Stan bez(Class<?> k, String... nazwy) { return dodaj(k, Set.of(nazwy), false); }
    /** Tylko wymienione zmienne. */
    Stan tylko(Class<?> k, String... nazwy) { return dodaj(k, Set.of(nazwy), true); }
    private Stan dodaj(Class<?> k, Set<String> n, boolean tylko) {
        for (Field f : k.getDeclaredFields()) {
            int m = f.getModifiers();
            if (!Modifier.isStatic(m) || Modifier.isFinal(m) || f.isSynthetic() || n.contains(f.getName()) != tylko) continue;
            try { f.setAccessible(true); inne.add(nowe(f.getType(), f.get(null))); pola.add(f); } catch (ReflectiveOperationException e) { throw new IllegalStateException(e); }
        }
        return this;
    }
    private static Object nowe(Class<?> t, Object v) throws ReflectiveOperationException {
        if (t.isPrimitive()) return v;
        if (t == Vector3f.class) return new Vector3f();
        if (!t.isArray() || v == null) return null;
        Class<?> c = t.getComponentType();
        int n = Array.getLength(v);
        Object o = Array.newInstance(c, n);
        if (c.isPrimitive() || !c.getName().startsWith("pl.licho.") || c.isRecord()) return o;
        Constructor<?> k = c.getDeclaredConstructor();
        k.setAccessible(true);
        for (int i = 0; i < n; i++) if (Array.get(v, i) != null) Array.set(o, i, k.newInstance());
        return o;
    }

    void zamien() {
        try {
            for (int i = 0; i < pola.size(); i++) { Field f = pola.get(i); Object v = f.get(null); f.set(null, inne.get(i)); inne.set(i, v); }
        } catch (IllegalAccessException e) { throw new IllegalStateException(e); }
    }
}
