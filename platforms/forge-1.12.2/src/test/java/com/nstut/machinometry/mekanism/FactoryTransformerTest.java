package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.mekanism.core.FactoryTransformer;
import java.io.InputStream;
import org.junit.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import static org.junit.Assert.*;

public final class FactoryTransformerTest {
    private static final String FACTORY = "mekanism.common.tile.TileEntityFactory";

    @Test public void observesPinnedFactoryOnceAndRefusesUnknownLayouts() throws Exception {
        ClassNode original = new ClassNode();
        try (InputStream input = getClass().getResourceAsStream("/mekanism/common/tile/TileEntityFactory.class")) {
            assertNotNull(input);
            new ClassReader(input).accept(original, 0);
        }
        FactoryTransformer transformer = new FactoryTransformer();
        byte[] bytes = write(original);
        assertSame(bytes, transformer.transform("Other", "Other", bytes));
        byte[] observed = transformer.transform(FACTORY, FACTORY, bytes);
        assertNotSame(bytes, observed);
        assertSame(observed, transformer.transform(FACTORY, FACTORY, observed));
        ClassNode result = new ClassNode();
        new ClassReader(observed).accept(result, 0);
        assertTrue(result.interfaces.contains(FactoryCounts.class.getName().replace('.', '/')));
        for (MethodNode method : original.methods)
            if ("operate".equals(method.name)) method.name = "unrecognized";
        byte[] changed = write(original);
        assertSame(changed, transformer.transform(FACTORY, FACTORY, changed));
    }

    private static byte[] write(ClassNode node) {
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }
}
