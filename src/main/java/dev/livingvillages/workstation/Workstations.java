package dev.livingvillages.workstation;

import dev.livingvillages.LivingVillages;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

/// Связывает деревянные рабочие блоки с профессиями и распознаёт рабочие блоки старых миров.
public final class Workstations {
    private final DeferredBlock<WorkstationBlock> chopping;
    private final DeferredBlock<WorkstationBlock> wheat;
    private final DeferredBlock<WorkstationBlock> miner;

    /// Возвращает зарегистрированную колоду лесоруба.
    /// @return Блок рабочего места лесоруба.
    public Block chopping() { return chopping.get(); }

    /// Возвращает зарегистрированную ступу пшеничника.
    /// @return Блок рабочего места пшеничника.
    public Block wheat() { return wheat.get(); }

    /// Возвращает зарегистрированный верстак шахтёра.
    /// @return Блок рабочего места шахтёра.
    public Block miner() { return miner.get(); }

    /// Добавляет рабочие станции и их предметы в отложенную регистрацию.
    /// @param blocks Реестр блоков мода.
    /// @param items Реестр предметов мода.
    public Workstations(DeferredRegister.Blocks blocks, DeferredRegister.Items items) {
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

    /// Проверяет, может ли блок служить рабочим местом лесоруба.
    /// @param state Состояние блока.
    /// @return true для колоды лесоруба и старого верстака.
    public static boolean lumberjack(BlockState state) {
        return state.is(Blocks.CRAFTING_TABLE) || state.is(LivingVillages.workstations().chopping());
    }

    /// Возвращает рабочий блок лесоруба по типу, записанному в сохранении.
    /// @param data Состояние работника.
    /// @return Колода лесоруба или старый верстак.
    public static Block lumberjack(CompoundTag data) {
        return data.getBooleanOr("woodenBench", false) ? LivingVillages.workstations().chopping() : Blocks.CRAFTING_TABLE;
    }

    /// Запоминает тип рабочего блока лесоруба, если блок подходит профессии.
    /// @param data Изменяемое состояние работника.
    /// @param state Состояние рабочего блока.
    public static void remember(CompoundTag data, BlockState state) {
        if (lumberjack(state)) data.putBoolean("woodenBench", state.is(LivingVillages.workstations().chopping()));
    }

    /// Проверяет, записана ли у ремесленника новая деревянная станция.
    /// @param data Состояние работника.
    /// @return true, если ремесленник пользуется деревянной станцией.
    public static boolean woodenTrade(CompoundTag data) {
        return data.getBooleanOr("woodenTradeStation", false);
    }
}
