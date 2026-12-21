import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/** Рисует биомную одежду шахтёра по развёртке VillagerModel. Запуск через java tools/MinerSkins.java. */
final class MinerSkins {
    private static final Path OUTPUT = Path.of("src/main/resources/assets/livingvillages/textures/entity/villager/profession/miner");
    private static final int STRAP = 0x432a1e;
    private static final int BOOTS = 0x4c4947;
    private static final int FRAME = 0x65482d;
    private static final int LENS = 0xc2ac74;

    private record Style(String name, int coat, int shade, int sleeve, int hood, int trim, int accent, int belt) {}

    private static final Style[] STYLES = {
        new Style("plains",  0x725045, 0x51382f, 0x82594c, 0x000000, 0x624136, 0x49312a, 0x604021),
        new Style("desert",  0xe2c392, 0xb5976c, 0xeacda0, 0xd9b37b, 0xf0d6ae, 0xcd771f, 0x624020),
        new Style("savanna", 0x825936, 0x63422d, 0xb47b30, 0x000000, 0xe69a37, 0xc36c19, 0x58371f),
        new Style("taiga",   0x594032, 0x412c26, 0x644535, 0x533b30, 0xe2caa4, 0x704731, 0x53402b),
        new Style("snow",    0x354b6d, 0x263750, 0x42597a, 0x314461, 0xe4d4b9, 0x637a93, 0x63402b),
        new Style("jungle",  0x5e682e, 0x424b27, 0x707d35, 0x547922, 0x83a736, 0x5c3926, 0x573c27),
        new Style("swamp",   0x4d6e27, 0x344d20, 0x638731, 0x000000, 0x6d9632, 0x789735, 0x554126)
    };

    private enum Side { TOP, BASE, LEFT, FRONT, RIGHT, BACK }
    private interface Paint { int color(Side side, int x, int y); }

    private final Style style;
    private final BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);

    private MinerSkins(Style style) { this.style = style; }

    static void main() throws IOException {
        Files.createDirectories(OUTPUT);
        for (var style : STYLES) new MinerSkins(style).write();
        Files.copy(OUTPUT.resolve("plains.png"), OUTPUT.resolveSibling("miner.png"), StandardCopyOption.REPLACE_EXISTING);
    }

    private void write() throws IOException {
        box(32, 0, 8, 10, 8, this::head);
        if (is("jungle")) box(30, 47, 16, 16, 1, this::leafBrim);
        box(0, 38, 8, 20, 6, this::coat);
        box(16, 20, 8, 12, 6, this::coat);
        box(44, 22, 4, 8, 4, this::sleeve);
        box(40, 38, 8, 4, 4, this::crossedArms);
        box(0, 22, 4, 12, 4, (side, x, y) -> y < 6 && side != Side.BASE ? style.shade() : BOOTS);
        ImageIO.write(skin, "png", OUTPUT.resolve(style.name() + ".png").toFile());
    }

    private boolean is(String name) { return style.name().equals(name); }

    private int head(Side side, int x, int y) {
        if (side == Side.BASE) return 0;
        if (side == Side.TOP) return is("jungle") ? leaves(x, y) : style.hood();
        boolean front = side == Side.FRONT;
        if (front && y >= 3 && y <= 5 && x >= 2 && x <= 5) {
            if (y == 4 && x == 3) return LENS;
            if (y == 4 && x == 4) return 0x9e8756;
            return y == 3 ? FRAME : STRAP;
        }
        if (y == 4) return STRAP;
        return switch (style.name()) {
            case "desert" -> y < 4 ? (y == 3 ? style.trim() : style.hood())
                : !front || x == 0 || x == 7 ? style.trim() : 0;
            case "taiga" -> y < 4 ? (y >= 2 ? style.trim() : style.hood()) : 0;
            case "snow" -> y < 3 ? style.hood() : y == 3 || (front && (x == 0 || x == 7 || y == 9))
                ? style.trim() : front ? 0 : style.hood();
            case "savanna", "swamp" -> y == 3 || (!front && (side == Side.BACK ? x >= 3 && x <= 5 : x == 0) && y >= 5 && y < 8)
                ? style.trim() : 0;
            case "jungle" -> y < 4 ? leaves(x, y) : !front && y <= 6 && x % 3 == 0 ? style.hood() : 0;
            default -> 0;
        };
    }

    private int leafBrim(Side side, int x, int y) {
        if (side != Side.FRONT && side != Side.BACK) return 0;
        int edge = Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y));
        if (edge < 2 || edge == 2 && (x + y) % 4 == 0 || x >= 4 && x <= 11 && y >= 4 && y <= 11) return 0;
        return leaves(x, y);
    }

    private int leaves(int x, int y) {
        return switch (Math.floorMod(2 * x + y + x / 2, 6)) {
            case 0, 1 -> style.trim();
            case 2 -> style.coat();
            default -> style.hood();
        };
    }

    private int coat(Side side, int x, int y) {
        if (side == Side.BASE) return style.shade();
        if (side == Side.TOP) return is("snow") || is("taiga") ? style.trim() : style.coat();
        boolean front = side == Side.FRONT;
        if (y == 10 || y == 11) return y == 10 ? style.belt() : STRAP;
        if ((is("taiga") || is("snow")) && (y == 0 || y == 1 && front || y >= 18)) return style.trim();
        if (is("desert")) {
            if (y >= 18 || y == 5 && !front) return x <= 1 || x >= 6 ? style.accent() : style.trim();
            if (front && y <= 3 && x >= 2 && x <= 5) return 0x45562b;
        }
        if (is("savanna") && y >= 18) return style.accent();
        if (front && (x == 3 || x == 4) && y >= 12) return x == 3 ? style.shade() : style.coat();
        if (is("jungle") || is("swamp")) {
            if (Math.floorMod(x / 2 + y / 2 * 3, 7) == 0) return style.accent();
            if (Math.floorMod(x + y / 2, 5) == 0) return style.shade();
        }
        if (front && y <= 8 && (x == 1 && y >= 3 || x == 5 && y >= 6)) return style.shade();
        return is("savanna") && y < 4 ? style.sleeve() : style.coat();
    }

    private int sleeve(Side side, int x, int y) {
        if (is("desert") && y >= 5 && side != Side.TOP) return style.accent();
        if (is("snow") && (side == Side.BASE || y >= 6)) return style.trim();
        if (is("jungle") && y >= 3) return style.accent();
        return style.sleeve();
    }

    private int crossedArms(Side side, int x, int y) {
        if (is("snow")) return x == 3 || x == 4 ? style.shade() : style.trim();
        if (is("savanna") && (x <= 1 || x >= 6)) return 0xc99768;
        if (is("jungle")) return style.accent();
        if (is("swamp") && (x + y / 2) % 4 == 0) return style.accent();
        return x == 3 || x == 4 ? style.shade() : style.sleeve();
    }

    private void box(int u, int v, int width, int height, int depth, Paint paint) {
        face(u + depth, v, width, depth, Side.TOP, paint);
        face(u + depth + width, v, width, depth, Side.BASE, paint);
        face(u, v + depth, depth, height, Side.LEFT, paint);
        face(u + depth, v + depth, width, height, Side.FRONT, paint);
        face(u + depth + width, v + depth, depth, height, Side.RIGHT, paint);
        face(u + 2 * depth + width, v + depth, width, height, Side.BACK, paint);
    }

    private void face(int u, int v, int width, int height, Side side, Paint paint) {
        int lighting = switch (side) {
            case TOP -> 7;
            case BASE, BACK -> -6;
            case RIGHT -> -3;
            default -> 0;
        };
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int color = paint.color(side, x, y);
                if (color == 0) continue;
                int grain = Math.floorMod(11 * x + 17 * y + x * y * 5 + u + v, 13) - 6;
                skin.setRGB(u + x, v + y, shade(color, grain + lighting));
            }
        }
    }

    private static int shade(int rgb, int offset) {
        int red = Math.clamp((rgb >> 16 & 255) + offset, 0, 255);
        int green = Math.clamp((rgb >> 8 & 255) + offset, 0, 255);
        int blue = Math.clamp((rgb & 255) + offset, 0, 255);
        return 0xff000000 | red << 16 | green << 8 | blue;
    }
}
