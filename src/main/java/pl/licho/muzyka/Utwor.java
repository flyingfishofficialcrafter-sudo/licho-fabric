package pl.licho.muzyka;

/**
 * Migawka tego, co gra. Czasy w milisekundach: {@code pozycja} to miejsce w utworze w chwili {@code czas} (System.nanoTime),
 * {@code dlugosc} 0 znaczy, że program jej nie podał. {@code numer} zmienia się z utworem. {@code okladka} to surowy plik obrazka
 * (PNG, JPG albo inny) lub null; może dojść chwilę po zmianie utworu, więc nową poznaje się po innej tablicy. Tablicy nie wolno zmieniać.
 */
public record Utwor(String tytul, String wykonawca, String album, String program, boolean spotify, boolean gra,
                    long dlugosc, long pozycja, long czas, double tempo, int numer, byte[] okladka,
                    boolean mozePauza, boolean mozeNastepny, boolean mozePoprzedni, boolean mozePrzewijac) {
    /** Miejsce w utworze w tej chwili; między odczytami płynie samo. */
    public long pozycjaTeraz() {
        long t = gra ? pozycja + (long) ((System.nanoTime() - czas) / 1e6 * tempo) : pozycja;
        return Math.max(0, dlugosc > 0 ? Math.min(t, dlugosc) : t);
    }
    /** Postęp od 0 do 1. */
    public float postep() { return dlugosc > 0 ? (float) pozycjaTeraz() / dlugosc : 0; }
}
