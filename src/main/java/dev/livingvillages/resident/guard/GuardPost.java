package dev.livingvillages.resident.guard;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/// Назначение хранится в состоянии блока, дежурный и требование чертежа хранятся отдельно.
public final class GuardPost extends Block {
    static final IntegerProperty DUTY = IntegerProperty.create("duty", 0, 3);
    enum Duty {
        /// Свободный пост.
        NONE,
        /// Пост лучника.
        ARCHER,
        /// Пост стражника.
        GUARD,
        /// Пост рыцаря.
        KNIGHT
    }

    /// Создаёт блок поста с заданными свойствами Minecraft.
    /// @param properties Свойства блока Minecraft.
    public GuardPost(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(DUTY, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(DUTY);
    }

    private static Duty duty(ItemStack item) {
        if (item.getItem() instanceof BowItem || item.getItem() instanceof CrossbowItem) return Duty.ARCHER;
        if (item.is(ItemTags.SPEARS)) return Duty.GUARD;
        if (item.is(ItemTags.SWORDS)) return Duty.KNIGHT;
        return Duty.NONE;
    }

    @Override
    protected InteractionResult useItemOn(ItemStack item, BlockState state, Level level, BlockPos pos,
                                          Player player, InteractionHand hand, BlockHitResult hit) {
        var duty = duty(item);
        if (duty == Duty.NONE) return InteractionResult.TRY_WITH_EMPTY_HAND;
        if (!player.mayBuild()) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) server.setBlockAndUpdate(pos, state.setValue(DUTY, duty.ordinal()));
        return InteractionResult.SUCCESS;
    }
}
