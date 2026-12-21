package dev.livingvillages;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;

/** Деревянное рабочее место, которое при установке поворачивается лицом к игроку. */
final class WorkstationBlock extends HorizontalDirectionalBlock {
    private final boolean crafting;

    WorkstationBlock(Properties properties, boolean crafting) {
        super(properties);
        this.crafting = crafting;
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /**
     * Разворачивает лицевую сторону рабочего места к установившему его игроку.
     * @param context положение и направление взгляда при установке
     * @return исходное состояние блока с выбранной стороной
     */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!crafting) return InteractionResult.PASS;
        if (!level.isClientSide()) {
            var access = ContainerLevelAccess.create(level, pos);
            player.openMenu(new SimpleMenuProvider((id, inventory, user) -> new CraftingMenu(id, inventory, access) {
                /**
                 * Проверяет, что стол всё ещё на месте, а игрок рядом с ним.
                 * @param user игрок, открывший меню
                 * @return может ли игрок продолжать пользоваться столом
                 */
                @Override
                public boolean stillValid(Player user) {
                    return stillValid(access, user, WorkstationBlock.this);
                }
            }, Component.translatable(getDescriptionId())));
        }
        return InteractionResult.SUCCESS;
    }
}
