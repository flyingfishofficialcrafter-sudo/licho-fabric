package pl.licho.mixin;

import com.mojang.blaze3d.font.GlyphProvider;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.font.FontManager;
import net.minecraft.client.gui.font.FontOption;
import net.minecraft.client.gui.font.FontSet;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import pl.licho.Pismo;

/** Pozwala podmienić litery wybranego zestawu bez przeładowania całej gry. */
@Mixin(FontManager.class)
abstract class FontManagerMixin implements Pismo.Zestawy {
    @Shadow @Final private Map<Identifier, FontSet> fontSets;
    @Shadow private FontSet createFontSet(Identifier id, List<GlyphProvider.Conditional> l, Set<FontOption> o) { throw new AssertionError(); }
    @Shadow private static Set<FontOption> getFontOptions(Options o) { throw new AssertionError(); }
    @Unique private final Map<Identifier, List<GlyphProvider.Conditional>> licho$zwykle = new HashMap<>();
    @Unique private boolean licho$nasz;

    @Inject(method = "createFontSet", at = @At("HEAD"))
    private void licho$zapamietaj(Identifier id, List<GlyphProvider.Conditional> l, Set<FontOption> o, CallbackInfoReturnable<FontSet> ci) {
        if (!licho$nasz && licho$zwykle != null) licho$zwykle.put(id, l);
    }
    @Inject(method = "apply", at = @At("RETURN"))
    private void licho$po(CallbackInfo ci) { pl.licho.Paczki.odNowa(); Pismo.poPrzeladowaniu(); }

    @Override public void licho$podmien(Identifier id, GlyphProvider g) {
        List<GlyphProvider.Conditional> l = new ArrayList<>();
        if (g != null) l.add(new GlyphProvider.Conditional(g, FontOption.Filter.ALWAYS_PASS));
        List<GlyphProvider.Conditional> z = licho$zwykle.get(id);
        l.addAll(z != null ? z : licho$zwykle.getOrDefault(Identifier.withDefaultNamespace("default"), List.of()));
        licho$nasz = true;
        try {
            // Najpierw zamknąć stary: oba zestawy nazywają swoje obrazki tak samo, a zamykanie idzie po nazwie.
            FontSet stary = fontSets.remove(id);
            if (stary != null) stary.close();
            fontSets.put(id, createFontSet(id, l, getFontOptions(Minecraft.getInstance().options)));
        } finally { licho$nasz = false; }
    }
}
