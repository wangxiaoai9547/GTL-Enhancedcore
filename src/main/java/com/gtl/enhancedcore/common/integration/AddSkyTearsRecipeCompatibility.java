package com.gtl.enhancedcore.common.integration;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** Skip empty match sets in ADD’s world-fragment recipe callback. */
public final class AddSkyTearsRecipeCompatibility {
    public static final String MARKER =
            "com.gtl.enhancedcore.mixin.gtladditions.AddSkyTearsRecipeCompatibilityMixin";
    public static final String TARGET = "com/gtladd/gtladditions/common/modify/SkyTearsAndGregHeart";
    private static final String STACK = "net/minecraft/world/item/ItemStack";

    private AddSkyTearsRecipeCompatibility() {}

    public static void transform(ClassNode node) {
        if (!TARGET.equals(node.name)) return;
        var method = node.methods.stream().filter(value -> value.desc.equals(
                "(Lcom/gregtechceu/gtceu/data/recipe/builder/GTRecipeBuilder;Ljava/util/function/Consumer;)V")
                && (value.name.equals("init$lambda$4") || value.name.startsWith("lambda$init$")))
                .findFirst().orElse(null);
        if (method == null) return;
        JumpInsnNode empty = null, continuation = null;
        for (var instruction : method.instructions) {
            if (empty == null && instruction.getOpcode() == Opcodes.ARRAYLENGTH
                    && next(instruction) instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.IFLE)
                empty = jump;
            if (instruction instanceof MethodInsnNode call && call.owner.equals(STACK)
                    && call.desc.equals("(Lnet/minecraft/world/item/Item;)Z")
                    && (call.name.equals("is") || call.name.equals("m_150930_"))) {
                if (next(call) instanceof JumpInsnNode jump && jump.getOpcode() == Opcodes.IFEQ) continuation = jump;
                break;
            }
        }
        if (empty == null || continuation == null || empty.label == continuation.label
                || !op(next(empty.label), Opcodes.ALOAD)
                || !op(next(next(empty.label)), Opcodes.ICONST_0)
                || !op(next(next(next(empty.label))), Opcodes.AALOAD)
                || !op(next(continuation.label), Opcodes.ALOAD)
                || !(next(next(continuation.label)) instanceof MethodInsnNode loop)
                || !loop.owner.equals("java/util/Iterator") || !loop.name.equals("hasNext"))
            return; // 版本结构不同则跳过，避免阻断启动；调用方不依赖此处是否改动。
        // Both labels already have empty operand stacks and valid frames. No recipe content is rewritten.
        empty.label = continuation.label;
    }

    private static AbstractInsnNode next(AbstractInsnNode node) {
        do { node = node.getNext(); } while (node != null && node.getOpcode() < 0);
        return node;
    }
    private static boolean op(AbstractInsnNode node, int opcode) {
        return node != null && node.getOpcode() == opcode;
    }
}
