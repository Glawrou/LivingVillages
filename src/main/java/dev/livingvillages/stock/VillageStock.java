package dev.livingvillages.stock;

import dev.livingvillages.construction.Furnishings;
import dev.livingvillages.village.Plots;
import java.util.*;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;

/// Индекс количества вещей. Сами предметы остаются в сундуках до получения.
@EventBusSubscriber(modid = "livingvillages")
public final class VillageStock {
    private long refreshedAt = Long.MIN_VALUE;
    private int budget;

    @SubscribeEvent
    static void loaded(ChunkEvent.Load event) {
        if (event.getLevel() instanceof ServerLevel level && event.getChunk() instanceof LevelChunk chunk
            && level.getServer().isSameThread()) {
            var stock = Plots.stock(level);
            if (stock != null) chunk.getBlockEntitiesPos().forEach(stock::invalidate);
        }
    }

    /// Источник припасов, которым разрешено пользоваться жителю.
    /// @param pos Координаты блока в мире.
    /// @param item Предмет, доступный в источнике.
    /// @param count Количество предметов, известное индексу.
    public record Source(BlockPos pos, Item item, int count) {}
    private record Store(String village, CompoundTag counts) {}
    private final Map<BlockPos, Store> stores = new HashMap<>();
    private final Map<String, Map<String, Set<BlockPos>>> locations = new HashMap<>();
    private final LinkedHashSet<BlockPos> dirty = new LinkedHashSet<>();
    private final Runnable changed;

    /// Создаёт индекс запасов с действием для отметки изменений.
    /// @param changed Действие для отметки изменений в сохранении.
    public VillageStock(Runnable changed) {
        this.changed = changed;
    }

    /// Индексирует хранилища по записи о доме и деревне.
    /// @param village Идентификатор деревни.
    /// @param home Запись дома с координатами хранилищ.
    public void register(String village, CompoundTag home) {
        var boxes = home.getCompoundOrEmpty("stores");
        for (String key : boxes.keySet()) {
            var pos = BlockPos.of(Long.parseLong(key));
            index(village, pos, boxes.getCompoundOrEmpty(key));
        }
    }

    private void index(String village, BlockPos pos, CompoundTag counts) {
        stores.put(pos, new Store(village, counts));
        for (String item : counts.keySet()) positions(village, item).add(pos);
        dirty.add(pos);
    }

    /// Обновляет положения складских сундуков при переносе запасов.
    /// @param village Идентификатор деревни.
    /// @param home Запись дома с координатами хранилищ.
    /// @param positions Позиции проверяемых или перенесённых сундуков.
    public void relocate(String village, CompoundTag home, Set<BlockPos> positions) {
        var boxes = home.getCompoundOrEmpty("stores");
        for (String key : List.copyOf(boxes.keySet())) {
            var pos = BlockPos.of(Long.parseLong(key));
            if (positions.contains(pos)) continue;
            boxes.remove(key);
            var old = stores.remove(pos);
            if (old != null) for (String item : old.counts.keySet()) positions(village, item).remove(pos);
            dirty.remove(pos);
        }
        for (var pos : positions) {
            String key = Long.toString(pos.asLong());
            if (boxes.contains(key)) continue;
            var counts = new CompoundTag();
            boxes.put(key, counts);
            index(village, pos, counts);
        }
        home.put("stores", boxes);
        changed.run();
    }

    private Set<BlockPos> positions(String village, String item) {
        return locations.computeIfAbsent(village, ignored -> new HashMap<>())
            .computeIfAbsent(item, ignored -> new LinkedHashSet<>());
    }

    /// Отмечает позицию, запас которой следует пересчитать.
    /// @param pos Позиция блока в мире.
    public void invalidate(BlockPos pos) {
        if (stores.containsKey(pos)) dirty.add(pos.immutable());
    }

    private static String key(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    private void refresh(ServerLevel level, BlockPos pos) {
        var store = stores.get(pos);
        if (store == null || !level.isLoaded(pos)) return;
        var next = new CompoundTag();
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest
            && chest.getPersistentData().contains("livingvillages")) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                var stack = chest.getItem(i);
                if (stack.isEmpty()) continue;
                String item = key(stack.getItem());
                next.putInt(item, next.getIntOr(item, 0) + stack.getCount());
            }
        }
        var counts = store.counts;
        if (next.equals(counts)) return;
        for (String item : List.copyOf(counts.keySet())) {
            positions(store.village, item).remove(pos);
            counts.remove(item);
        }
        counts.merge(next);
        for (String item : counts.keySet()) positions(store.village, item).add(pos);
        changed.run();
    }

    List<Source> find(ServerLevel level, String village, Item item, int count, Predicate<BlockPos> allowed) {
        return find(level, village, Map.of(item, count), allowed);
    }

    /// Обновляет помеченные записи запасов в загруженной части измерения.
    /// @param level Серверное измерение.
    public void refreshPending(ServerLevel level) {
        if (refreshedAt != level.getGameTime()) {
            refreshedAt = level.getGameTime();
            budget = 32;
        }
        while (budget > 0 && !dirty.isEmpty()) {
            budget--;
            refresh(level, dirty.removeFirst());
        }
    }

    List<Source> find(ServerLevel level, String village, Map<Item, Integer> request, Predicate<BlockPos> allowed) {
        refreshPending(level);
        var sources = new ArrayList<Source>();
        for (var entry : request.entrySet()) {
            int remaining = entry.getValue();
            String item = key(entry.getKey());
            for (var pos : positions(village, item)) {
                if (remaining <= 0) break;
                if (dirty.contains(pos) || !allowed.test(pos) || !level.isLoaded(pos)) continue;
                int count = Math.min(remaining, stores.get(pos).counts.getIntOr(item, 0));
                sources.add(new Source(pos, entry.getKey(), count));
                remaining -= count;
            }
        }
        return sources;
    }

    /// Выбирает источники требуемых материалов с учётом разрешений.
    /// @param level Серверное измерение.
    /// @param village Идентификатор деревни.
    /// @param request Требуемые предметы и их количества.
    /// @param allowed Проверка доступности позиции источника.
    /// @return Источники материалов из индекса деревни.
    public List<Source> findMaterials(ServerLevel level, String village, Map<Item, Integer> request, Predicate<BlockPos> allowed) {
        var matches = new ArrayList<Source>();
        var index = locations.getOrDefault(village, Map.of());
        for (var entry : request.entrySet()) {
            var item = entry.getKey();
            var tag = Furnishings.family(item);
            if (tag == null) {
                matches.addAll(find(level, village, item, entry.getValue(), allowed));
                continue;
            }
            int remaining = entry.getValue();
            for (String id : List.copyOf(index.keySet())) {
                var variant = BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.parse(id));
                if (!Furnishings.accepts(item, new ItemStack(variant))) continue;
                var sources = find(level, village, variant, remaining, allowed);
                matches.addAll(sources);
                remaining -= sources.stream().mapToInt(Source::count).sum();
                if (remaining <= 0) break;
            }
        }
        return matches;
    }

    ItemStack transfer(ServerLevel level, String village, Source source, net.minecraft.world.Container bag) {
        var pos = source.pos();
        var store = stores.get(pos);
        if (store == null || !store.village.equals(village) || !level.isLoaded(pos)) return ItemStack.EMPTY;
        invalidate(pos);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest
            && chest.getPersistentData().contains("livingvillages")) {
            for (int i = 0; i < chest.getContainerSize(); i++) {
                var stored = chest.getItem(i);
                if (!stored.is(source.item())) continue;
                var destination = new Stock(bag);
                int count = destination.insert(stored.copyWithCount(Math.min(source.count(), stored.getCount())));
                if (count == 0) continue;
                var taken = chest.removeItem(i, count);
                if (taken.isEmpty()) return ItemStack.EMPTY;
                destination.commit();
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }
}
