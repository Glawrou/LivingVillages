package dev.livingvillages.resident.action;

import dev.livingvillages.resident.Worker;
import dev.livingvillages.stock.Stock;
import dev.livingvillages.village.Plots;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/// Предоставляет общие действия жителей мода для явного вызова из серверной логики.
public final class ResidentActions {
    private ResidentActions() {}

    /// Поворачивает взгляд жителя к точке мира.
    /// @param resident действующий житель
    /// @param point точка в мировых координатах
    /// @return принята ли команда
    public static boolean lookAt(Villager resident, Vec3 point) {
        if (server(resident) == null || !finite(point)) return false;
        resident.getLookControl().setLookAt(point);
        return true;
    }

    /// Поворачивает взгляд жителя к глазам сущности в том же мире.
    /// @param resident действующий житель
    /// @param target сущность, на которую нужно посмотреть
    /// @return принята ли команда
    public static boolean lookAt(Villager resident, Entity target) {
        if (server(resident) == null || !nearbyEntity(resident, target)) return false;
        resident.getLookControl().setLookAt(target);
        return true;
    }

    /// Следует за игроком с короткой дистанцией остановки.
    /// @param resident действующий житель
    /// @param player игрок в том же мире
    /// @param ticks положительная длительность в игровых тиках
    /// @return принято ли задание
    public static boolean follow(Villager resident, Player player, long ticks) {
        return followTarget(resident, player, ticks);
    }

    /// Следует за другим жителем мода с короткой дистанцией остановки.
    /// @param resident действующий житель
    /// @param villager житель мода, за которым нужно идти
    /// @param ticks положительная длительность в игровых тиках
    /// @return принято ли задание
    public static boolean follow(Villager resident, Villager villager, long ticks) {
        return villager != null && Worker.matches(villager) && followTarget(resident, villager, ticks);
    }

    /// Кладёт один предмет выбранного вида из сумки в основную руку.
    /// @param resident действующий житель
    /// @param item вид предмета
    /// @return находится ли предмет в руке. Если старый предмет не помещается обратно, обмен отменяется
    public static boolean hold(Villager resident, Item item) {
        if (server(resident) == null || item == null) return false;
        var old = resident.getMainHandItem();
        if (old.is(item)) return true;
        var bag = resident.getInventory();
        for (int i = 0; i < bag.getContainerSize(); i++) {
            if (!bag.getItem(i).is(item)) continue;
            var stock = new Stock(bag);
            var chosen = stock.takeOne(i);
            if (!old.isEmpty() && !stock.add(List.of(old))) continue;
            stock.commit();
            resident.setItemSlot(EquipmentSlot.MAINHAND, chosen);
            resident.setGuaranteedDrop(EquipmentSlot.MAINHAND);
            return true;
        }
        return false;
    }

    /// Проигрывает два кивка и ванильный звук согласия.
    /// @param resident действующий житель
    /// @return начался ли жест
    public static boolean agree(Villager resident) {
        var level = server(resident);
        return level != null && ResidentGestures.start(resident, level, ResidentGestures.Gesture.AGREE);
    }

    /// Проигрывает два качания головой в стороны и ванильный звук отказа.
    /// @param resident действующий житель
    /// @return начался ли жест
    public static boolean disagree(Villager resident) {
        var level = server(resident);
        return level != null && ResidentGestures.start(resident, level, ResidentGestures.Gesture.DISAGREE);
    }

    /// Отправляет жителя бегом к входу в его зарегистрированный дом на срок до 600 тиков.
    /// @param resident действующий житель с построенным домом
    /// @return принято ли задание
    public static boolean runHome(Villager resident) {
        var level = server(resident);
        if (level == null) return false;
        var data = Worker.state(resident, level);
        return data.contains("plot") && data.getIntOr("tier", 0) > 0
            && ResidentOrders.start(resident, level, ResidentOrders.Kind.HOME, null, null, 600);
    }

    /// Сопровождает игрока и защищает его от нападающих.
    /// @param resident действующий житель
    /// @param player защищаемый игрок в том же мире
    /// @param ticks положительная длительность в игровых тиках
    /// @return принято ли задание
    public static boolean protect(Villager resident, Player player, long ticks) {
        return protectTarget(resident, player, ticks);
    }

    /// Сопровождает другого жителя и защищает его от нападающих.
    /// @param resident действующий житель
    /// @param villager защищаемый житель в том же мире
    /// @param ticks положительная длительность в игровых тиках
    /// @return принято ли задание
    public static boolean protect(Villager resident, Villager villager, long ticks) {
        return protectTarget(resident, villager, ticks);
    }

    /// Отправляет жителя пешком к достижимой точке мира на срок до 600 тиков.
    /// @param resident действующий житель
    /// @param point точка в мировых координатах
    /// @return принято ли задание
    public static boolean walkTo(Villager resident, Vec3 point) {
        var level = server(resident);
        return level != null && finite(point)
            && ResidentOrders.start(resident, level, ResidentOrders.Kind.WALK, null, point, 600);
    }

    /// Начинает ближнюю атаку на игрока, если он доступен для боя.
    /// @param resident действующий житель
    /// @param player цель в том же мире
    /// @return принято ли задание
    public static boolean attack(Villager resident, Player player) {
        return attack(resident, (LivingEntity)player);
    }

    /// Начинает ближнюю атаку на живое существо на срок до 1200 тиков.
    /// @param resident действующий житель
    /// @param target цель в том же мире
    /// @return принято ли задание
    public static boolean attack(Villager resident, LivingEntity target) {
        var level = server(resident);
        return level != null && nearbyEntity(resident, target) && ResidentCombat.canFight(resident, target)
            && ResidentOrders.start(resident, level, ResidentOrders.Kind.ATTACK, target.getUUID(), null, 1200);
    }

    /// Проигрывает ванильные частицы злости вокруг жителя.
    /// @param resident действующий житель
    /// @return отправлено ли событие
    public static boolean anger(Villager resident) {
        return particleEvent(resident, EntityEvent.VILLAGER_ANGRY);
    }

    /// Проигрывает ванильные частицы радости, которые видны при росте уровня профессии.
    /// @param resident действующий житель
    /// @return отправлено ли событие
    public static boolean joy(Villager resident) {
        return particleEvent(resident, EntityEvent.VILLAGER_HAPPY);
    }

    /// Поручает жителю подойти и сломать блок в указанной клетке.
    /// @param resident действующий житель
    /// @param point мировая точка внутри клетки блока
    /// @return принято ли задание для загруженной клетки вне чужих участков
    public static boolean breakBlock(Villager resident, Vec3 point) {
        return blockWork(resident, point, ResidentWork.Kind.BREAK, null, 1200);
    }

    /// Ищет ближайший блок указанного вида в пределах восьми блоков по горизонтали и вертикали и поручает его сломать.
    /// @param resident действующий житель
    /// @param type вид блока
    /// @return найден ли подходящий блок и принято ли задание
    public static boolean breakBlock(Villager resident, Block type) {
        var level = server(resident);
        if (level == null || type == null || type.defaultBlockState().isAir()) return false;
        var pos = ResidentWork.findBlock(resident, level, type);
        return pos != null && ResidentOrders.startWork(resident, level,
            new ResidentWork(ResidentWork.Kind.BREAK, pos, type), 1200);
    }

    /// Поручает собрать доступные предметы с земли в сумку, начиная с ближайших в радиусе восьми блоков.
    /// @param resident действующий житель
    /// @return принято ли задание на сбор
    public static boolean pickUpNearbyItems(Villager resident) {
        var level = server(resident);
        return level != null && ResidentOrders.startWork(resident, level,
            new ResidentWork(ResidentWork.Kind.PICKUP, resident.blockPosition(), null), 600);
    }

    /// Поручает срубить естественное дерево, складывая древесину в сумку.
    /// @param resident действующий житель
    /// @param point мировая точка внутри бревна дерева
    /// @return принято ли задание для загруженной клетки вне чужих участков
    public static boolean fellTree(Villager resident, Vec3 point) {
        return blockWork(resident, point, ResidentWork.Kind.TREE, null, 4800);
    }

    /// Поручает поставить блок в указанной клетке. При успехе расходует один предмет из сумки.
    /// @param resident действующий житель
    /// @param point мировая точка внутри клетки для установки
    /// @param type вид устанавливаемого блока
    /// @return принято ли задание для загруженной клетки вне чужих участков
    public static boolean placeBlock(Villager resident, Vec3 point, Block type) {
        return type != null && !type.defaultBlockState().isAir()
            && blockWork(resident, point, ResidentWork.Kind.PLACE, type, 600);
    }

    /// Отменяет временную команду и жест. Обычный распорядок продолжится в следующий такт.
    /// @param resident действующий житель
    /// @return принята ли команда возврата
    public static boolean returnToWork(Villager resident) {
        var level = server(resident);
        if (level == null) return false;
        ResidentOrders.cancel(resident, level);
        ResidentGestures.cancel(resident);
        return true;
    }

    /// Поручает убрать растительность и снег и срубить деревья, стволы которых целиком входят в область.
    /// @param resident действующий житель
    /// @param pos нижний угол области в мировых координатах
    /// @param scale положительные размеры области по X, Y и Z в блоках
    /// @return принято ли задание
    public static boolean clearArea(Villager resident, Vec3 pos, Vec3 scale) {
        return terrainWork(resident, pos, scale, false);
    }

    /// Поручает очистить 20 слоёв над площадкой и засыпать открытые углубления землёй.
    /// @param resident действующий житель
    /// @param pos угол площадки на высоте первого свободного блока
    /// @param scale ширина по X, глубина засыпки по Y и длина по Z в блоках
    /// @return принято ли задание
    public static boolean levelGround(Villager resident, Vec3 pos, Vec3 scale) {
        return terrainWork(resident, pos, scale, true);
    }

    /// Ведёт игрока к точке, останавливаясь примерно в пяти блоках от него и продолжая, когда тот приблизится.
    /// @param resident действующий житель
    /// @param player сопровождаемый игрок в том же мире
    /// @param point точка назначения в мировых координатах
    /// @return принято ли задание
    public static boolean guidePlayer(Villager resident, Player player, Vec3 point) {
        var level = server(resident);
        if (level == null || !nearbyEntity(resident, player) || !finite(point)) return false;
        var goal = BlockPos.containing(point);
        return !level.isOutsideBuildHeight(goal) && level.getWorldBorder().isWithinBounds(goal)
            && ResidentOrders.start(resident, level, ResidentOrders.Kind.GUIDE, player.getUUID(), point, 6000);
    }

    private static boolean terrainWork(Villager resident, Vec3 pos, Vec3 scale, boolean grade) {
        var level = server(resident);
        if (level == null || !finite(pos) || !finite(scale)) return false;
        var work = ResidentTerrain.create(level, pos, scale, grade);
        return work != null && ResidentOrders.startWork(resident, level, work, Long.MAX_VALUE);
    }

    private static boolean blockWork(Villager resident, Vec3 point, ResidentWork.Kind kind, Block type, long ticks) {
        var level = server(resident);
        if (level == null || !finite(point)) return false;
        var pos = BlockPos.containing(point);
        return ResidentWork.usable(resident, level, Plots.of(level), pos)
            && ResidentOrders.startWork(resident, level, new ResidentWork(kind, pos, type), ticks);
    }

    /// Создаёт поручение сломать подходящий блок с учётом проверки разрешений.
    /// @param resident Житель, участвующий в операции.
    /// @param pos Позиция блока в мире.
    /// @param expected Ожидаемое состояние целевого блока.
    /// @param allowed Проверка разрешения для позиции блока.
    /// @return true, если поручение принято.
    public static boolean breakBlock(Villager resident, BlockPos pos, BlockState expected, Predicate<BlockPos> allowed) {
        var level = server(resident);
        return level != null && ResidentWork.usable(resident, level, Plots.of(level), pos)
            && allowed.test(pos) && ResidentOrders.startWork(resident, level, new ResidentWork(pos, expected, allowed), 600);
    }

    /// Создаёт поручение сломать подходящий блок с учётом проверки разрешений.
    /// @param resident Житель, участвующий в операции.
    /// @param type Запрошенный тип блока.
    /// @param allowed Проверка разрешения для позиции блока.
    /// @return true, если поручение принято.
    public static boolean breakBlock(Villager resident, Block type, Predicate<BlockPos> allowed) {
        var level = server(resident);
        if (level == null || type == null || type.defaultBlockState().isAir()) return false;
        var pos = ResidentWork.findBlock(resident, level, type, allowed);
        return pos != null && ResidentOrders.startWork(resident, level,
            new ResidentWork(pos, level.getBlockState(pos), allowed), 1200);
    }

    /// Назначает действие с блоком после проверки цели и разрешений.
    /// @param resident Житель, участвующий в операции.
    /// @param pos Позиция блока в мире.
    /// @param kind Тип работы.
    /// @param type Запрошенный тип блока.
    /// @param ticks Длительность в игровых тактах.
    /// @param allowed Проверка разрешения для позиции блока.
    /// @return true, если работа принята.
    public static boolean blockWork(Villager resident, BlockPos pos, ResidentWork.Kind kind, Block type, long ticks,
                             Predicate<BlockPos> allowed) {
        var level = server(resident);
        return level != null && ResidentWork.usable(resident, level, Plots.of(level), pos) && allowed.test(pos)
            && ResidentOrders.startWork(resident, level, new ResidentWork(kind, pos, type, allowed), ticks);
    }

    /// Назначает расчистку или выравнивание ограниченной области.
    /// @param resident Житель, участвующий в операции.
    /// @param point Точка отсчёта в блоках мира.
    /// @param size Размер области по осям в блоках.
    /// @param grade true для выравнивания рельефа после расчистки.
    /// @param allowed Проверка разрешения для позиции блока.
    /// @return true, если область допустима и поручение принято.
    public static boolean terrainWork(Villager resident, Vec3 point, Vec3 size, boolean grade, Predicate<BlockPos> allowed) {
        var level = server(resident);
        if (level == null) return false;
        var work = ResidentTerrain.create(level, point, size, grade, allowed);
        return work != null && ResidentOrders.startWork(resident, level, work, 6000);
    }

    private static boolean followTarget(Villager resident, LivingEntity target, long ticks) {
        var level = server(resident);
        return level != null && nearbyEntity(resident, target)
            && ResidentOrders.start(resident, level, ResidentOrders.Kind.FOLLOW, target.getUUID(), null, ticks);
    }

    private static boolean protectTarget(Villager resident, LivingEntity target, long ticks) {
        var level = server(resident);
        return level != null && nearbyEntity(resident, target)
            && ResidentOrders.start(resident, level, ResidentOrders.Kind.PROTECT, target.getUUID(), null, ticks);
    }

    private static boolean particleEvent(Villager resident, byte event) {
        var level = server(resident);
        if (level == null) return false;
        level.broadcastEntityEvent(resident, event);
        return true;
    }

    private static ServerLevel server(Villager resident) {
        return resident != null && resident.level() instanceof ServerLevel level && level.getServer().isSameThread()
            && resident.isAlive() && Worker.matches(resident) ? level : null;
    }

    private static boolean nearbyEntity(Villager resident, Entity target) {
        return target != null && target != resident && target.isAlive() && target.level() == resident.level();
    }

    private static boolean finite(Vec3 point) {
        return point != null && Double.isFinite(point.x) && Double.isFinite(point.y) && Double.isFinite(point.z);
    }
}
