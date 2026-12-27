package com.nstut.machinometry.mekanism.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Mekanism 9.8.3.390 has no lane events. Observe only successful branches of its factory. */
public final class FactoryTransformer implements IClassTransformer {
    private static final String OBSERVER = "com/nstut/machinometry/mekanism/FactoryCounts";
    private static final String LANES = "machinometry$lanes", CYCLES = "machinometry$cycles";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null || !"mekanism.common.tile.TileEntityFactory".equals(mapped)) return bytes;
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces.contains(OBSERVER)) return bytes;
        int charged = 0, completed = 0;
        for (MethodNode method : node.methods) {
            if (method.name.equals("onUpdate") && method.desc.equals("()V")) {
                method.instructions.insert(change(node.name, LANES, true));
                method.instructions.insert(change(node.name, CYCLES, true));
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    // Exactly one of two mutually exclusive charges per working lane.
                    if (insn.getOpcode() != PUTFIELD) continue;
                    FieldInsnNode field = (FieldInsnNode) insn;
                    if (field.owner.equals(node.name) && field.name.equals("electricityStored") && field.desc.equals("D")) {
                        method.instructions.insert(insn, change(node.name, LANES, false));
                        charged++;
                    }
                }
            } else if (method.name.equals("operate") && method.desc.equals("(II)V")) {
                // operate can return before running a recipe. Observe its five direct
                // recipe calls only, excluding nested helpers and the earlier guards.
                for (AbstractInsnNode insn : method.instructions.toArray()) {
                    if (insn.getOpcode() != INVOKEVIRTUAL) continue;
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (call.owner.startsWith("mekanism/common/recipe/machines/")
                            && (call.name.equals("operate") || call.name.equals("output")) && call.desc.endsWith(")V")) {
                        method.instructions.insert(insn, change(node.name, CYCLES, false));
                        completed++;
                    }
                }
            }
        }
        // Unknown bytecode must leave the factory untouched and its meters unavailable.
        if (charged != 2 || completed != 5) return bytes;
        node.interfaces.add(OBSERVER);
        expose(node, LANES);
        expose(node, CYCLES);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static InsnList change(String owner, String field, boolean reset) {
        InsnList code = new InsnList();
        code.add(new VarInsnNode(ALOAD, 0));
        if (reset) {
            code.add(new InsnNode(ICONST_0));
        } else {
            code.add(new InsnNode(DUP));
            code.add(new FieldInsnNode(GETFIELD, owner, field, "I"));
            code.add(new InsnNode(ICONST_1));
            code.add(new InsnNode(IADD));
        }
        code.add(new FieldInsnNode(PUTFIELD, owner, field, "I"));
        return code;
    }

    private static void expose(ClassNode node, String name) {
        node.fields.add(new FieldNode(ACC_PRIVATE | ACC_TRANSIENT, name, "I", null, null));
        MethodNode method = new MethodNode(ACC_PUBLIC, name, "()I", null, null);
        method.instructions.add(new VarInsnNode(ALOAD, 0));
        method.instructions.add(new FieldInsnNode(GETFIELD, node.name, name, "I"));
        method.instructions.add(new InsnNode(IRETURN));
        node.methods.add(method);
    }
}
