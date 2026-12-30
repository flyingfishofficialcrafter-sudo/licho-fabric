package pl.licho;

import com.mojang.blaze3d.pipeline.RenderTarget;

/** Gdy podgląd w menu rysuje swoją scenę, gra i efekty Licha malują na jego obrazku zamiast na ekranie. */
public final class Plotno {
    public static RenderTarget inne;
    private Plotno() { }
}
