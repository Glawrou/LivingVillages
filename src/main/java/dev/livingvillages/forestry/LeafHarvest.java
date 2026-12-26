package dev.livingvillages.forestry;

import dev.livingvillages.math.graph.BreadthFirstSearch;
import dev.livingvillages.resident.Worker;
import dev.livingvillages.stock.Stock;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.LongStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockDropsEvent;

/// Связывает естественное опадание кроны с работником, срубившим её опору.
@EventBusSubscriber(modid = "livingvillages")
final class LeafHarvest extends SavedData {
    private static final SavedDataType<LeafHarvest> TYPE = new SavedDataType<>(
        Identifier.parse("livingvillages:leaf_harvest"), LeafHarvest::new,
        CompoundTag.CODEC.xmap(LeafHarvest::new, LeafHarvest::save));
    private static final long LIFETIME = 12000;
    private record Claim(UUID owner, long expires) {}
    private record Step(BlockPos pos, int depth) {}
    private final Map<Long, Claim> claims = new HashMap<>();
    private long nextCleanup;

    private LeafHarvest() {}

    private LeafHarvest(CompoundTag tag) {
        for (String key : tag.keySet()) {
            var owner = UUID.fromString(key);
            long[] pairs = tag.getLongArray(key).orElseThrow();
            for (int i = 0; i + 1 < pairs.length; i += 2) claims.put(pairs[i], new Claim(owner, pairs[i + 1]));
        }
    }

    private CompoundTag save() {
        var groups = new HashMap<UUID, LongStream.Builder>();
        claims.forEach((pos, claim) -> groups.computeIfAbsent(claim.owner(), k -> LongStream.builder())
            .add(pos).add(claim.expires()));
        var tag = new CompoundTag();
        groups.forEach((owner, entries) -> tag.putLongArray(owner.toString(), entries.build().toArray()));
        return tag;
    }

    static LeafHarvest of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(TYPE);
    }

    void felled(ServerLevel level, BlockPos log, UUID owner) {
        long now = level.getGameTime();
        if (now >= nextCleanup) {
            if (claims.values().removeIf(c -> c.expires() <= now)) setDirty();
            nextCleanup = now + 600;
        }
        // Ваниль пересчитает расстояния на следующих тиках. Идём только от снятой опоры наружу.
        var claim = new Claim(owner, now + LIFETIME);
        var support = new Step(log, 0);
        var tree = BreadthFirstSearch.search(support, step -> outwardLeaves(level, step), step -> false);
        if (tree.nodes().size() <= 1) return;
        for (var leaf : tree.nodes()) {
            if (leaf.depth() != 0) claims.put(leaf.pos().asLong(), claim);
        }
        setDirty();
    }

    private static List<Step> outwardLeaves(ServerLevel level, Step step) {
        if (step.depth() == 6) return List.of();
        var leaves = new ArrayList<Step>();
        int depth = step.depth() + 1;
        for (var side : Direction.values()) {
            var pos = step.pos().relative(side);
            if (!level.isLoaded(pos)) continue;
            var state = level.getBlockState(pos);
            if (TreeSurvey.naturalLeaf(state) && state.getValueOrElse(LeavesBlock.DISTANCE, 7) == depth) {
                leaves.add(new Step(pos, depth));
            }
        }
        return leaves;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    static void decay(BlockDropsEvent event) {
        var state = event.getState();
        if (event.getBreaker() != null || !event.getTool().isEmpty() || !TreeSurvey.naturalLeaf(state)
            || state.getValueOrElse(LeavesBlock.DISTANCE, 0) != 7) return;
        var level = event.getLevel();
        var harvest = of(level);
        var claim = harvest.claims.remove(event.getPos().asLong());
        if (claim == null) return;
        harvest.setDirty();
        if (claim.expires() <= level.getGameTime() || event.getDrops().isEmpty()) return;
        if (level.getEntity(claim.owner()) instanceof Villager worker && worker.isAlive() && Worker.matches(worker)) {
            var bag = new Stock(worker.getInventory());
            boolean full = false;
            var drops = event.getDrops().iterator();
            while (drops.hasNext()) {
                var drop = drops.next();
                var stack = drop.getItem();
                int left = stack.getCount() - bag.insert(stack);
                if (left == 0) drops.remove();
                else {
                    drop.setItem(stack.copyWithCount(left));
                    full = true;
                }
            }
            bag.commit();
            if (full) Worker.state(worker, level).putBoolean("full", true);
        }
    }
}
