package dev.livingvillages.resident.voice;

import java.util.Locale;
import java.util.regex.Pattern;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/// Распознаёт явное игровое поручение и извлекает ограниченные параметры из произнесённого текста.
/// @param action Тип действия.
/// @param speaker true, если команда указывает на говорящего.
/// @param ticks Длительность команды в игровых тактах.
/// @param item Идентификатор предмета или блока, если задан.
/// @param size Размеры области для команды расчистки или выравнивания в блоках.
public record ResidentVoiceCommand(Action action, boolean speaker, long ticks, Identifier item, Vec3 size) {
    enum Action {
        /// Посмотреть на цель.
        LOOK("look_at_target", "Look at the indicated point or entity."),
        /// Подойти к указанной точке.
        WALK("walk_to_target", "Walk to the indicated point."),
        /// Следовать за целью.
        FOLLOW("follow_target", "Follow the speaker or indicated player or resident."),
        /// Вернуться домой.
        HOME("run_home", "Run to your own home."),
        /// Защищать выбранную цель.
        PROTECT("protect_target", "Protect the speaker or indicated player or resident."),
        /// Атаковать выбранную цель.
        ATTACK("attack_target", "Attack the indicated creature in Minecraft."),
        /// Показать или взять предмет в руку.
        HOLD("hold_item", "Hold the requested item from your inventory."),
        /// Выразить согласие.
        AGREE("agree", "Nod in agreement."),
        /// Выразить отказ.
        DISAGREE("disagree", "Shake your head in disagreement."),
        /// Показать недовольство.
        ANGER("show_anger", "Show anger with particles."),
        /// Показать радость.
        JOY("show_joy", "Show joy with particles."),
        /// Сломать выбранный блок.
        BREAK("break_gazed_block", "Break the single indicated block."),
        /// Найти и сломать блок указанного типа.
        BREAK_TYPE("break_nearest_block", "Break the nearest block of the requested type."),
        /// Подобрать предмет.
        PICKUP("pick_up_items", "Pick up nearby items from the ground."),
        /// Срубить дерево.
        FELL("fell_gazed_tree", "Fell the indicated natural tree."),
        /// Поставить блок.
        PLACE("place_block", "Place the requested block against the indicated face."),
        /// Вернуться к обычной работе.
        RETURN("return_to_work", "Cancel the current order and resume your usual work."),
        /// Расчистить область.
        CLEAR("clear_area", "Clear plants, snow and natural trees in the indicated area."),
        /// Выровнять грунт.
        LEVEL("level_ground", "Level the indicated area."),
        /// Провести игрока к месту назначения.
        GUIDE("guide_player", "Guide the speaker to the indicated destination.");

        final String tool;
        final String description;
        Action(String tool, String description) { this.tool = tool; this.description = description; }
    }

    private static final long DEFAULT_TICKS = 600;
    private static final int MAX_SECONDS = 120;
    private static final int MAX_SIZE = 8;
    private static final Vec3 DEFAULT_SIZE = new Vec3(3, 3, 3);
    private static final String SIDE = "(\\d{1,2}|one|two|three|four|five|six|seven|eight|nine)";
    private static final Pattern DURATION = Pattern.compile("\\s+(?:(?:for|на)\\s+)?(\\d{1,3}|one|two|three|four|five|six|seven|eight|nine|ten|fifteen|twenty|thirty|sixty)\\s+(?:seconds?|secs?|секунд[уы]?|сек)$");
    private static final Pattern SIZE = Pattern.compile("^(?:размером |size )?" + SIDE + "\\s*(?:[xх×]|by|на|по)\\s*"
        + SIDE + "\\s*(?:(?:[xх×]|by|на|по)\\s*" + SIDE + ")?(?:\\s+(?:blocks?|блок[аов]*))?$");
    private static final Pattern ITEM = Pattern.compile("^(?:возьми в руку|возьми|hold|take in your hand|take out|take|equip) (.+)$");
    private static final Pattern SHOW_ITEM = Pattern.compile("^(?:покажи(?: мне)?|show me) (?:the |an? )?(яблоко|хлеб|факел|apple|bread|torch)$");
    private static final Pattern PLACE = Pattern.compile("^(?:поставь|положи|place|put) (.+)$");
    private static final Pattern BREAK_TYPE = Pattern.compile("^(?:сломай|разбей|разрушь|break|destroy) (?:(?:ближайший|ближайшую|ближайшее|the nearest|nearest) )?(.+)$");
    private static final Pattern INDICATED = Pattern.compile("^(look at|walk to|go to|follow|protect|guard|attack|guide me to|lead me to|посмотри на|подойди к|следуй за|защити|защищай|охраняй|атакуй|отведи меня к|проводи меня к) (?:this|that|этот|эта|это|эту|этого|этой|этому|этим) [\\p{L} -]+$");

    /// Разбирает распознанную фразу в типизированную команду жителю.
    /// @param utterance Распознанная фраза пользователя.
    /// @return Команда или null для фразы без распознаваемого действия.
    public static ResidentVoiceCommand parse(String utterance) {
        String phrase = normalize(utterance);
        var duration = DURATION.matcher(phrase);
        long ticks = DEFAULT_TICKS;
        if (duration.find()) {
            int seconds = number(duration.group(1));
            ticks = seconds >= 1 && seconds <= MAX_SECONDS ? seconds * 20L : 0;
            phrase = phrase.substring(0, duration.start());
        }

        var simple = switch (phrase) {
            case "look at me", "посмотри на меня" -> simple(Action.LOOK, true, ticks);
            case "look at this", "look at that", "look at it", "look there", "посмотри сюда", "посмотри туда", "посмотри на это", "посмотри на него", "посмотри на неё" -> simple(Action.LOOK, false, ticks);
            case "go there", "go here", "walk there", "walk to this spot", "walk to this point", "иди туда", "иди сюда", "подойди туда", "подойди сюда", "иди к этой точке" -> simple(Action.WALK, false, ticks);
            case "come here", "come to me", "walk to me", "подойди ко мне", "иди ко мне" -> simple(Action.WALK, true, ticks);
            case "follow me", "иди за мной", "следуй за мной" -> simple(Action.FOLLOW, true, ticks);
            case "follow him", "follow her", "follow them", "follow that player", "follow that villager", "follow this villager", "иди за ним", "иди за ней", "следуй за ним", "следуй за ней", "следуй за этим жителем", "следуй за этим игроком" -> simple(Action.FOLLOW, false, ticks);
            case "go home", "run home", "run to your house", "беги домой", "иди домой", "возвращайся домой" -> simple(Action.HOME, false, ticks);
            case "protect me", "guard me", "защищай меня", "защити меня", "охраняй меня" -> simple(Action.PROTECT, true, ticks);
            case "protect him", "protect her", "protect them", "guard that villager", "protect that villager", "protect that player", "защити его", "защити её", "защити этого жителя", "защити этого игрока", "охраняй его", "защищай его" -> simple(Action.PROTECT, false, ticks);
            case "attack it", "attack him", "attack her", "attack this mob", "attack that mob", "attack that creature", "attack that player", "атакуй его", "атакуй её", "атакуй это существо", "атакуй этого моба", "атакуй этого игрока" -> simple(Action.ATTACK, false, ticks);
            case "agree", "nod", "согласись", "кивни" -> simple(Action.AGREE, false, ticks);
            case "disagree", "shake your head", "откажись", "покачай головой" -> simple(Action.DISAGREE, false, ticks);
            case "show anger", "get angry", "be angry", "разозлись", "покажи злость" -> simple(Action.ANGER, false, ticks);
            case "show joy", "be happy", "rejoice", "порадуйся", "покажи радость", "обрадуйся" -> simple(Action.JOY, false, ticks);
            case "break this block", "break that block", "destroy this block", "cut this block", "cut down this block", "chop this block", "chop down this block", "сломай этот блок", "разломай этот блок", "разрушь этот блок", "сруби этот блок", "разбей этот блок" -> simple(Action.BREAK, false, ticks);
            case "pick up items", "pick up the items", "pick up nearby items", "pick up the items from the ground", "pick up the items off the ground", "collect the items", "collect items from the ground", "подбери предметы", "собери предметы", "подбери предметы с земли", "собери предметы с земли" -> simple(Action.PICKUP, false, ticks);
            case "cut down this tree", "cut down that tree", "cut this tree", "chop down this tree", "chop this tree", "fell this tree", "сруби это дерево", "спили это дерево" -> simple(Action.FELL, false, ticks);
            case "return to work", "get back to work", "go back to work", "resume your work", "stop following me", "cancel the order", "вернись к работе", "возвращайся к работе", "продолжай работу", "отмени поручение", "отмени команду", "перестань идти за мной" -> simple(Action.RETURN, false, ticks);
            case "guide me there", "lead me there", "show me the way there", "проводи меня туда", "отведи меня туда", "покажи дорогу туда", "сопроводи меня туда" -> simple(Action.GUIDE, false, ticks);
            default -> null;
        };
        if (simple != null) return simple;
        var indicated = INDICATED.matcher(phrase);
        if (indicated.matches()) {
            var action = switch (indicated.group(1)) {
                case "look at", "посмотри на" -> Action.LOOK;
                case "walk to", "go to", "подойди к" -> Action.WALK;
                case "follow", "следуй за" -> Action.FOLLOW;
                case "protect", "guard", "защити", "защищай", "охраняй" -> Action.PROTECT;
                case "attack", "атакуй" -> Action.ATTACK;
                default -> Action.GUIDE;
            };
            return simple(action, false, ticks);
        }

        for (String prefix : new String[] {"расчисти участок", "расчисти эту область", "clear this area", "clear the area", "clear the plot"}) {
            if (phrase.equals(prefix) || phrase.startsWith(prefix + " ")) return area(Action.CLEAR, phrase.substring(prefix.length()));
        }
        for (String prefix : new String[] {"выровняй участок", "выровняй эту площадку", "level this area", "level the area", "level the ground", "level the site", "flatten this area"}) {
            if (phrase.equals(prefix) || phrase.startsWith(prefix + " ")) return area(Action.LEVEL, phrase.substring(prefix.length()));
        }

        var hold = ITEM.matcher(phrase);
        if (hold.matches()) return withItem(Action.HOLD, hold.group(1));
        var showItem = SHOW_ITEM.matcher(phrase);
        if (showItem.matches()) return withItem(Action.HOLD, showItem.group(1));
        var place = PLACE.matcher(phrase);
        if (place.matches()) return withItem(Action.PLACE, place.group(1));
        var destroy = BREAK_TYPE.matcher(phrase);
        if (destroy.matches()) return withItem(Action.BREAK_TYPE, destroy.group(1));
        return null;
    }

    private static ResidentVoiceCommand simple(Action action, boolean speaker, long ticks) {
        return new ResidentVoiceCommand(action, speaker, ticks, null, null);
    }

    private static ResidentVoiceCommand area(Action action, String tail) {
        String argument = tail.strip();
        if (argument.isEmpty()) return new ResidentVoiceCommand(action, false, DEFAULT_TICKS, null, DEFAULT_SIZE);
        var size = SIZE.matcher(argument);
        if (!size.matches()) return new ResidentVoiceCommand(action, false, DEFAULT_TICKS, null, null);
        int x = number(size.group(1));
        int y = size.group(3) == null ? (int)DEFAULT_SIZE.y : number(size.group(2));
        int z = number(size.group(3) == null ? size.group(2) : size.group(3));
        var bounded = x >= 1 && y >= 1 && z >= 1 && x <= MAX_SIZE && y <= MAX_SIZE && z <= MAX_SIZE ? new Vec3(x, y, z) : null;
        return new ResidentVoiceCommand(action, false, DEFAULT_TICKS, null, bounded);
    }

    private static ResidentVoiceCommand withItem(Action action, String argument) {
        String name = argument.replaceFirst("^(?:(?:the|a|an) )?(?:блок |block of )?", "")
            .replaceFirst(" (?:здесь|сюда|тут|here|there|в руку|in your hand|in hand)$", "");
        String id = switch (name) {
            case "это", "этот предмет", "этот блок", "this", "this item", "this block", "it" -> "";
            case "камень", "камня" -> "stone";
            case "булыжник", "булыжника" -> "cobblestone";
            case "земля", "землю", "земли" -> "dirt";
            case "доска", "доску", "доски", "дубовые доски", "oak plank", "planks" -> "oak_planks";
            case "дубовое бревно", "дубового бревна" -> "oak_log";
            case "песок", "песка" -> "sand";
            case "яблоко" -> "apple";
            case "факел" -> "torch";
            case "хлеб" -> "bread";
            case "топор", "деревянный топор", "axe" -> "wooden_axe";
            case "каменный топор" -> "stone_axe";
            case "железный топор" -> "iron_axe";
            case "кирка", "кирку", "деревянная кирка", "деревянную кирку", "pickaxe" -> "wooden_pickaxe";
            case "каменная кирка", "каменную кирку" -> "stone_pickaxe";
            case "железная кирка", "железную кирку" -> "iron_pickaxe";
            case "лопата", "лопату", "деревянная лопата", "деревянную лопату", "shovel" -> "wooden_shovel";
            default -> name.replace(' ', '_');
        };
        var item = id.isEmpty() ? null : Identifier.tryParse(id);
        if (!id.isEmpty() && item == null) item = Identifier.parse("livingvillages:unknown_voice_item");
        return new ResidentVoiceCommand(action, false, DEFAULT_TICKS, item, null);
    }

    private static int number(String value) {
        return switch (value) {
            case "one" -> 1;
            case "two" -> 2;
            case "three" -> 3;
            case "four" -> 4;
            case "five" -> 5;
            case "six" -> 6;
            case "seven" -> 7;
            case "eight" -> 8;
            case "nine" -> 9;
            case "ten" -> 10;
            case "fifteen" -> 15;
            case "twenty" -> 20;
            case "thirty" -> 30;
            case "sixty" -> 60;
            default -> Integer.parseInt(value);
        };
    }

    private static String normalize(String utterance) {
        return utterance.strip().toLowerCase(Locale.ROOT).replaceFirst("[.!?…]+$", "")
            .replaceFirst("^(?:please|пожалуйста)[, ]+", "").replaceFirst("[, ]+(?:please|пожалуйста)$", "")
            .replaceAll("\\s+", " ");
    }
}
