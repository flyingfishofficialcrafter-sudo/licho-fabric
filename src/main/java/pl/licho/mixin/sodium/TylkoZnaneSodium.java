package pl.licho.mixin.sodium;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Przyspieszacz świata wchodzi tylko do wersji Sodium, na której był sprawdzony. Z każdą inną gra działa po staremu. */
public final class TylkoZnaneSodium implements IMixinConfigPlugin {
    private boolean znane;
    @Override public void onLoad(String p) { znane = FabricLoader.getInstance().getModContainer("sodium").map(m -> m.getMetadata().getVersion().getFriendlyString().split("[+-]", 2)[0].equals("0.8.12")).orElse(false); }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String cel, String mixin) { return znane; }
    @Override public void acceptTargets(Set<String> a, Set<String> b) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) { }
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) {
        if (!m.endsWith(".BezDrugiegoPlotu")) return;
        for (MethodNode f : c.methods) {
            if (!f.name.endsWith("$sodium$postRender") || !f.desc.endsWith(")V")) continue;
            InsnList l = new InsnList();
            LabelNode dalej = new LabelNode();
            l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "pl/licho/szybko/Opoznienie", "pilnuje", "()Z", false));
            l.add(new JumpInsnNode(Opcodes.IFEQ, dalej));
            l.add(new InsnNode(Opcodes.RETURN));
            l.add(dalej);
            l.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            f.instructions.insert(l);
        }
    }
}
