package dev.livingvillages.resident.guard;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.BlockState;

/// Отделяет назначение поста от резерва смены и фактического прибытия.
public final class GuardRoster {
    private final Map<BlockPos, CompoundTag> posts = new HashMap<>();
    private final Runnable changed;

    /// Восстанавливает реестр постов из сохранённого состояния.
    /// @param saved Сохранённые записи постов.
    /// @param changed Действие для отметки изменений сохранения.
    public GuardRoster(CompoundTag saved, Runnable changed) {
        this.changed = changed;
        for (String key : saved.keySet()) posts.put(BlockPos.of(Long.parseLong(key)), saved.getCompoundOrEmpty(key));
    }

    /// Создаёт снимок постов для записи в сохранение.
    /// @return Тег с состоянием постов.
    public CompoundTag save() {
        var result = new CompoundTag();
        posts.forEach((pos, post) -> result.put(Long.toString(pos.asLong()), post.copy()));
        return result;
    }

    /// Обновляет запись поста после изменения блока.
    /// @param pos Позиция блока в мире.
    /// @param state Состояние блока.
    public void update(BlockPos pos, BlockState state) {
        if (state.getBlock() instanceof GuardPost) {
            var post = new CompoundTag();
            post.putInt("duty", state.getValue(GuardPost.DUTY));
            posts.put(pos.immutable(), post);
        } else posts.remove(pos);
        changed.run();
    }

    private static boolean matches(CompoundTag post, GuardPost.Duty duty) {
        return post != null && post.getIntOr("duty", 0) == duty.ordinal();
    }

    BlockPos find(BlockPos origin, GuardPost.Duty duty, long now, Predicate<BlockPos> allowed) {
        return posts.entrySet().stream().filter(e -> matches(e.getValue(), duty)
            && e.getValue().getLongOr("until", 0) <= now && allowed.test(e.getKey()))
            .map(Map.Entry::getKey).min(Comparator.comparingDouble(origin::distSqr)).orElse(null);
    }

    boolean reserve(BlockPos pos, GuardPost.Duty duty, String owner, long now, long end) {
        var post = posts.get(pos);
        if (!matches(post, duty) || post.getLongOr("until", 0) > now) return false;
        post.putString("owner", owner);
        post.putLong("until", end);
        post.putBoolean("occupied", false);
        changed.run();
        return true;
    }

    boolean assigned(BlockPos pos, String owner, long now) {
        var post = posts.get(pos);
        return post != null && owner.equals(post.getStringOr("owner", "")) && now < post.getLongOr("until", 0);
    }

    void occupy(BlockPos pos, String owner, long now) {
        if (!assigned(pos, owner, now) || posts.get(pos).getBooleanOr("occupied", false)) return;
        posts.get(pos).putBoolean("occupied", true);
        changed.run();
    }

    /// Временно освобождает пост, пока охранник восстанавливается.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    public void leaveForTreatment(String owner, CompoundTag data) {
        if (!data.contains("post")) return;
        var post = posts.get(BlockPos.of(data.getLongOr("post", 0)));
        data.remove("postArrival");
        data.remove("postProgress");
        data.remove("postAttempt");
        data.remove("postDistance");
        if (post != null && owner.equals(post.getStringOr("owner", ""))) {
            post.putBoolean("occupied", false);
            changed.run();
        }
    }

    /// Снимает назначение охранника и освобождает его пост.
    /// @param owner Идентификатор владельца.
    /// @param data Сохраняемое состояние жителя.
    public void release(String owner, CompoundTag data) {
        if (!data.contains("post")) return;
        var post = posts.get(BlockPos.of(data.getLongOr("post", 0)));
        leaveForTreatment(owner, data);
        data.remove("post");
        if (post == null || !owner.equals(post.getStringOr("owner", ""))) return;
        post.remove("owner");
        post.remove("until");
        post.remove("occupied");
        changed.run();
    }
}
