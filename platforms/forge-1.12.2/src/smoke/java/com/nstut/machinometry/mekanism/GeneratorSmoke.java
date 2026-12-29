package com.nstut.machinometry.mekanism;

import com.nstut.machinometry.api.ProbeBlockEntity;
import com.nstut.machinometry.api.Reading;
import mekanism.api.gas.GasStack;
import mekanism.common.MekanismBlocks;
import mekanism.common.MekanismFluids;
import mekanism.generators.common.FusionReactor;
import mekanism.generators.common.tile.TileEntityBioGenerator;
import mekanism.generators.common.GeneratorsBlocks;
import mekanism.generators.common.GeneratorsItems;
import mekanism.generators.common.item.ItemHohlraum;
import mekanism.generators.common.tile.reactor.TileEntityReactorBlock;
import mekanism.common.capabilities.Capabilities;
import net.minecraft.tileentity.TileEntity;
import mekanism.generators.common.tile.turbine.TileEntityTurbineRotor;
import mekanism.generators.common.tile.turbine.TileEntityTurbineCasing;
import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/** Kept off the base-only smoke path when the optional Generators module is absent. */
final class GeneratorSmoke {
    private static double energy;
    private static int producingTicks;

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    private static void mount(WorldServer world, BlockPos target, String id) {
        world.setBlockState(target.north(), ForgeRegistries.BLOCKS.getValue(
                new ResourceLocation(MekanismMeters.ID, id)).getDefaultState());
    }

    private static Reading probe(WorldServer world, BlockPos target) {
        return ((ProbeBlockEntity) world.getTileEntity(target.north())).reading();
    }

    private static void turbine(WorldServer world, BlockPos center) {
        // GeneratorBlock 1 in Mekanism 9.8.3. Fit both blades before closing the casing.
        BlockPos rotorPos = center.down();
        world.setBlockState(rotorPos, GeneratorsBlocks.Generator.getStateFromMeta(7));
        TileEntityTurbineRotor rotor = (TileEntityTurbineRotor) world.getTileEntity(rotorPos);
        require(rotor.addBlade() && rotor.addBlade(), "Rotor rejected blades");
        world.setBlockState(center.up(), GeneratorsBlocks.Generator.getStateFromMeta(9));
        for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++)
            world.setBlockState(center.add(x, 0, z), x == 0 && z == 0
                    ? GeneratorsBlocks.Generator.getStateFromMeta(8) : MekanismBlocks.BasicBlock2.getStateFromMeta(6));
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            if (Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) != 2) continue;
            int meta = x == 0 && y == -1 && z == -2 ? 11 : x == 0 && y == 2 && z == 0 ? 12 : 10;
            world.setBlockState(center.add(x, y, z), GeneratorsBlocks.Generator.getStateFromMeta(meta));
        }
        mount(world, center.north(2).down(), "turbine_production");
        mount(world, center.north(2), "turbine_rotation");
    }

    private static void reactor(WorldServer world, BlockPos center) {
        // FusionReactor.createFrame uses a truncated shell, with the controller on top.
        for (int x = -2; x <= 2; x++) for (int y = -2; y <= 2; y++) for (int z = -2; z <= 2; z++) {
            int radius = Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z)));
            if (radius != 2 || Math.abs(x) + Math.abs(y) + Math.abs(z) > 4) continue;
            if (x == 0 && y == 2 && z == 0) continue;
            IBlockState state = x == 2 && y == 0 && z == 0 ? GeneratorsBlocks.ReactorGlass.getStateFromMeta(1)
                    : GeneratorsBlocks.Reactor.getStateFromMeta(1);
            world.setBlockState(center.add(x, y, z), state);
        }
        world.setBlockState(center.up(2), GeneratorsBlocks.Reactor.getStateFromMeta(0));
        mount(world, center.north(2).west(), "chemical_production");
        mount(world, center.north(2).east(), "chemical_consumption");
        mount(world, center.north(2), "fusion_plasma");
        mount(world, center.north(2).up(), "fusion_injection");
    }

    static void tick(WorldServer world, BlockPos tank, int age) {
        BlockPos bioPos = tank.south(3).up(5);
        BlockPos wheel = tank.west(9).up(5);
        BlockPos core = tank.east(8).up(5);
        BlockPos valvePos = wheel.north(2).down();
        if (age == 1) {
            turbine(world, wheel);
            reactor(world, core);
            world.setBlockState(bioPos, GeneratorsBlocks.Generator.getStateFromMeta(4));
            TileEntityBioGenerator bio = (TileEntityBioGenerator) world.getTileEntity(bioPos);
            bio.bioFuelSlot.setFluid(100);
            bio.electricityStored = bio.maxEnergy - 1;
            mount(world, bioPos, "generator_output");
        } else if (age == 2) {
            TileEntityBioGenerator bio = (TileEntityBioGenerator) world.getTileEntity(bioPos);
            require(bio.electricityStored == bio.maxEnergy
                    && Measurements.read(Dial.GENERATOR_OUTPUT, bio).value().intValueExact() == 1,
                    "Bio generator missed partial acceptance");
        } else if (age == 10) {
            require(probe(world, bioPos).value().signum() == 0, "Full bio generator reported production");
        } else if (age == 65) {
            TileEntityTurbineCasing valve = (TileEntityTurbineCasing) world.getTileEntity(valvePos);
            require(valve.structure != null && valve.structure.blades == 2, "Unformed turbine or missing blades");
            FluidStack steam = new FluidStack(FluidRegistry.getFluid("steam"), valve.structure.getFluidCapacity());
            IFluidHandler input = valve.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.NORTH);
            require(input != null && input.fill(steam, true) == steam.amount,
                    "Turbine refused steam");
            energy = valve.getEnergy();
            TileEntity control = world.getTileEntity(core.up(2));
            FusionReactor fusion = ((TileEntityReactorBlock) control).fusionReactor;
            require(fusion != null && fusion.isFormed(), "Unformed reactor");
            ItemStack capsule = new ItemStack(GeneratorsItems.Hohlraum);
            GeneratorsItems.Hohlraum.setGas(capsule, new GasStack(MekanismFluids.FusionFuel, ItemHohlraum.MAX_GAS));
            fusion.getInventory().set(0, capsule);
            fusion.setInjectionRate(8);
            fusion.getDeuteriumTank().receive(new GasStack(MekanismFluids.Deuterium, 500), true);
            fusion.getTritiumTank().receive(new GasStack(MekanismFluids.Tritium, 500), true);
            world.getTileEntity(core.east(2)).getCapability(Capabilities.LASER_RECEPTOR_CAPABILITY, EnumFacing.EAST)
                    .receiveLaserEnergy(2E9, EnumFacing.EAST);
        } else if (age > 65 && age < 90) {
            TileEntityTurbineCasing valve = (TileEntityTurbineCasing) world.getTileEntity(valvePos);
            double generated = valve.getEnergy() - energy;
            Reading production = Measurements.read(Dial.TURBINE_PRODUCTION, valve);
            Reading speed = Measurements.read(Dial.TURBINE_ROTATION, valve);
            energy = valve.getEnergy();
            require(production.available(), "Steam production unavailable on a formed turbine");
            require(Math.abs(generated - production.value().doubleValue()) < 1E-6,
                    "Turbine tick " + age + " generated " + generated + " J, reported " + production.value());
            if (generated == 0) return;
            producingTicks++;
            require(speed.available() && speed.value().signum() > 0 && speed.value().doubleValue() <= 100,
                    "Invalid live turbine rotation");
        } else if (age == 90) {
            require(producingTicks > 0, "No turbine production over the observation window");
            require(probe(world, valvePos).available() && probe(world, valvePos).value().signum() > 0
                    && probe(world, wheel.north(2)).available() && probe(world, wheel.north(2)).value().signum() > 0,
                    "Mounted turbine readings missing");
            TileEntity control = world.getTileEntity(core.up(2));
            FusionReactor fusion = ((TileEntityReactorBlock) control).fusionReactor;
            require(fusion.isBurning() && fusion.getInventory().get(0).isEmpty()
                    && fusion.getTritiumTank().getStored() < 500 && fusion.getDeuteriumTank().getStored() < 500,
                    "Reactor did not ignite and consume fuel");
            require(probe(world, core.north(2).west()).value().intValueExact() == 8
                    && probe(world, core.north(2).east()).value().intValueExact() == 8, "Wrong D-T mixing or burn");
            Reading temperature = Measurements.read(Dial.FUSION_PLASMA, control);
            require(temperature.available() && temperature.value().doubleValue() == fusion.getPlasmaTemp() + 300,
                    "Plasma Kelvin conversion mismatch");
            require(probe(world, core.north(2)).available() && probe(world, core.north(2)).value().doubleValue() > 1E8
                    && probe(world, core.north(2).up()).available() && probe(world, core.north(2).up()).value().intValueExact() == 8,
                    "Mounted fusion readings missing");
            world.setBlockToAir(wheel.east(2));
            world.setBlockToAir(core.east(2));
        } else if (age == 140) {
            require(!probe(world, valvePos).available() && !probe(world, wheel.north(2)).available(), "Stale turbine");
            require(!probe(world, core.north(2)).available() && !probe(world, core.north(2).up()).available(), "Stale reactor");
            System.out.println("MACHINOMETRY_MEKANISM_1122_TURBINE_FUSION_PASS");
        }
    }
}
