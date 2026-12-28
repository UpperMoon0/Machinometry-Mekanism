package com.nstut.machinometry.mekanism.core;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.*;
import static org.objectweb.asm.Opcodes.*;

/** Observe narrowly scoped Mekanism 9.8.3.390 operations without linking optional Generators types. */
public final class FactoryTransformer implements IClassTransformer {
    private static final String OBSERVER = "com/nstut/machinometry/mekanism/FactoryCounts";
    private static final String LANES = "machinometry$lanes", CYCLES = "machinometry$cycles";

    @Override public byte[] transform(String name, String mapped, byte[] bytes) {
        if (bytes == null) return null;
        if ("mekanism.generators.common.tile.TileEntityBioGenerator".equals(mapped)
                || "mekanism.generators.common.tile.TileEntityGasGenerator".equals(mapped)
                || "mekanism.generators.common.tile.TileEntitySolarGenerator".equals(mapped)
                || "mekanism.generators.common.tile.TileEntityWindGenerator".equals(mapped)) return generation(bytes);
        if ("mekanism.generators.common.FusionReactor".equals(mapped)) return fusion(bytes);
        if (!"mekanism.common.tile.TileEntityFactory".equals(mapped)) return bytes;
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

    // Each generator has a single direct setEnergy call in onUpdate.
    // Bound the measurement to this synchronous clamped write, excluding
    // super.onUpdate's ejection and the charging slot's own transactions.
    private static byte[] generation(byte[] bytes) {
        String source = "com/nstut/machinometry/mekanism/GenerationCount";
        String field = "machinometry$generation";
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces.contains(source)) return bytes;
        int writes = 0;
        for (MethodNode method : node.methods) {
            if (!method.name.equals("onUpdate") || !method.desc.equals("()V")) continue;
            InsnList reset = new InsnList();
            reset.add(new VarInsnNode(ALOAD, 0));
            reset.add(new InsnNode(DCONST_0));
            reset.add(new FieldInsnNode(PUTFIELD, node.name, field, "D"));
            method.instructions.insert(reset);
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() != INVOKEVIRTUAL) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!call.owner.equals(node.name) || !call.name.equals("setEnergy") || !call.desc.equals("(D)V")) continue;
                InsnList before = new InsnList();
                before.add(new VarInsnNode(ALOAD, 0));
                before.add(new InsnNode(DUP));
                before.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, "getEnergy", "()D", false));
                before.add(new FieldInsnNode(PUTFIELD, node.name, field, "D"));
                method.instructions.insertBefore(insn, before);
                InsnList after = new InsnList();
                after.add(new VarInsnNode(ALOAD, 0));
                after.add(new InsnNode(DUP));
                after.add(new MethodInsnNode(INVOKEVIRTUAL, node.name, "getEnergy", "()D", false));
                after.add(new VarInsnNode(ALOAD, 0));
                after.add(new FieldInsnNode(GETFIELD, node.name, field, "D"));
                after.add(new InsnNode(DSUB));
                after.add(new FieldInsnNode(PUTFIELD, node.name, field, "D"));
                method.instructions.insert(insn, after);
                writes++;
            }
        }
        if (writes != 1) return bytes;
        node.interfaces.add(source);
        node.fields.add(new FieldNode(ACC_PRIVATE | ACC_TRANSIENT, field, "D", null, null));
        MethodNode getter = new MethodNode(ACC_PUBLIC, field, "()D", null, null);
        getter.instructions.add(new VarInsnNode(ALOAD, 0));
        getter.instructions.add(new FieldInsnNode(GETFIELD, node.name, field, "D"));
        getter.instructions.add(new InsnNode(DRETURN));
        node.methods.add(getter);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static final String FUSION = "com/nstut/machinometry/mekanism/FusionCounts";
    private static final String MIXED = "machinometry$mixed", BURNED = "machinometry$burned";

    // 9.8.3.390 calls each branch at most once per simulate(). Preserve each
    // original result on the operand stack and copy just the committed amount.
    private static byte[] fusion(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        if (node.interfaces.contains(FUSION)) return bytes;
        int reset = 0, mixed = 0, burned = 0;
        for (MethodNode method : node.methods) {
            if (method.name.equals("simulate") && method.desc.equals("()V")) {
                method.instructions.insert(change(node.name, MIXED, true));
                method.instructions.insert(change(node.name, BURNED, true));
                reset++;
            }
            boolean injecting = method.name.equals("injectFuel") && method.desc.equals("()V");
            boolean burning = method.name.equals("burnFuel") && method.desc.equals("()I");
            if (!injecting && !burning) continue;
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() != INVOKEVIRTUAL) continue;
                MethodInsnNode call = (MethodInsnNode) insn;
                if (!call.owner.equals("mekanism/api/gas/GasTank")) continue;
                InsnList copy = new InsnList();
                copy.add(new InsnNode(DUP));
                if (injecting && call.name.equals("receive") && call.desc.equals("(Lmekanism/api/gas/GasStack;Z)I")) {
                    mixed++;
                } else if (burning && call.name.equals("draw") && call.desc.equals("(IZ)Lmekanism/api/gas/GasStack;")) {
                    copy.add(new MethodInsnNode(INVOKESTATIC, FUSION, "amount", "(Lmekanism/api/gas/GasStack;)I", true));
                    burned++;
                } else continue;
                copy.add(new VarInsnNode(ALOAD, 0));
                copy.add(new InsnNode(SWAP));
                copy.add(new FieldInsnNode(PUTFIELD, node.name, injecting ? MIXED : BURNED, "I"));
                method.instructions.insert(insn, copy);
            }
        }
        if (reset != 1 || mixed != 1 || burned != 1) return bytes;
        node.interfaces.add(FUSION);
        expose(node, MIXED);
        expose(node, BURNED);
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
