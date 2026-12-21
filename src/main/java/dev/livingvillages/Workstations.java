package dev.livingvillages;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Связывает деревянные рабочие блоки с профессиями и распознаёт рабочие блоки старых миров. */
final class Workstations {
    final DeferredBlock<WorkstationBlock> chopping;
    final DeferredBlock<WorkstationBlock> wheat;
    final DeferredBlock<WorkstationBlock> miner;

    Workstations(DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
        chopping = register(blocks, items, "chopping_block", true);
        wheat = register(blocks, items, "wheat_mortar", false);
        miner = register(blocks, items, "miner_workbench", true);
    }

    private static DeferredBlock<WorkstationBlock> register(DeferredRegister.Blocks blocks, DeferredRegister.Items items,
            String name, boolean crafting) {
        var block = blocks.registerBlock(name, properties -> new WorkstationBlock(properties, crafting),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS).noOcclusion());
        items.registerSimpleBlockItem(block);
        return block;
    }

    static boolean lumberjack(BlockState state) {
        return state.is(Blocks.CRAFTING_TABLE) || state.is(LivingVillages.WORKSTATIONS.chopping.get());
    }

    static Block lumberjack(CompoundTag data) {
        return data.getBooleanOr("woodenBench", false) ? LivingVillages.WORKSTATIONS.chopping.get() : Blocks.CRAFTING_TABLE;
    }

    static void remember(CompoundTag data, BlockState state) {
        if (lumberjack(state)) data.putBoolean("woodenBench", state.is(LivingVillages.WORKSTATIONS.chopping.get()));
    }

    static boolean woodenTrade(CompoundTag data) {
        return data.getBooleanOr("woodenTradeStation", false);
    }
}
