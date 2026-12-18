import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

/** Рисует слои профессии по развёртке VillagerModel. Запуск из корня проекта через java tools/LumberjackSkins.java. */
final class LumberjackSkins {
    private static final Path OUTPUT = Path.of("src/main/resources/assets/livingvillages/textures/entity/villager/profession/lumberjack");
    private static final int LEATHER = 0x70412b, EDGE = 0x492b21, BRASS = 0xd49b4c;
    private record Style(String name, int light, int mid, int dark, int cap, int trim) {}
    private static final Style[] STYLES = {
        new Style("plains",  0xc13e34, 0x852029, 0x421f23, 0x69402c, 0x3f261e),
        new Style("taiga",   0x47724d, 0x28503b, 0x192f2b, 0x654130, 0xb3906c),
        new Style("snow",    0x4c76ac, 0x304d79, 0x1e2d4d, 0x3d5b87, 0xe9e1d0),
        new Style("desert",  0xe4ac4e, 0xbb7931, 0x88512a, 0xe3c79c, 0xaa4525),
        new Style("savanna", 0xe17428, 0xa53c19, 0x5d2419, 0xe4af47, 0x9b5820),
        new Style("jungle",  0x78ae39, 0x387233, 0x193e28, 0x52822b, 0x274720),
        new Style("swamp",   0xa64471, 0x702c52, 0x3c1f37, 0x6a693c, 0x41442a)
    };

    private final BufferedImage skin = new BufferedImage(64, 64, BufferedImage.TYPE_INT_ARGB);
    private final Style style;

    private LumberjackSkins(Style style) { this.style = style; }

    static void main(String[] args) throws IOException {
        Files.createDirectories(OUTPUT);
        for (var style : STYLES) new LumberjackSkins(style).write();
    }

    private void write() throws IOException {
        hat();
        // Куртка, внутренний торс, рукава, сложенные руки и ботинки.
        box(0, 38, 8, 20, 6, this::coat);
        box(16, 20, 8, 12, 6, this::coat);
        box(44, 22, 4, 8, 4, this::sleeve);
        box(40, 38, 8, 4, 4, (side, x, y) -> plaid(x, y + 4));
        box(0, 22, 4, 12, 4, (side, x, y) -> y >= 11 ? 0x261d1b : y == 8 ? 0x604235
            : style.name.equals("swamp") ? 0x373534 : 0x422a22);
        ImageIO.write(skin, "png", OUTPUT.resolve(style.name + ".png").toFile());
    }

    private enum Side { TOP, BASE, LEFT, FRONT, RIGHT, BACK }
    private interface Paint { int color(Side side, int x, int y); }

    private void box(int u, int v, int width, int height, int depth, Paint paint) {
        face(u + depth, v, width, depth, Side.TOP, paint);
        face(u + depth + width, v, width, depth, Side.BASE, paint);
        face(u, v + depth, depth, height, Side.LEFT, paint);
        face(u + depth, v + depth, width, height, Side.FRONT, paint);
        face(u + depth + width, v + depth, depth, height, Side.RIGHT, paint);
        face(u + 2 * depth + width, v + depth, width, height, Side.BACK, paint);
    }

    private void face(int u, int v, int width, int height, Side side, Paint paint) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int rgb = paint.color(side, x, y);
                if (rgb == 0) continue;
                int grain = Math.floorMod(17 * x + 23 * y + x * y * 7 + u, 13) - 6;
                skin.setRGB(u + x, v + y, 0xff000000 | (rgb + grain * 0x010101));
            }
        }
    }

    private int plaid(int x, int y) {
        return switch ((x / 2 & 1) + (y / 2 & 1)) {
            case 0 -> style.light;
            case 1 -> style.mid;
            default -> style.dark;
        };
    }

    private int sleeve(Side side, int x, int y) {
        if (side == Side.BASE || side != Side.TOP && y >= 7)
            return style.name.equals("snow") ? style.trim : style.dark;
        return plaid(x, y);
    }

    private int coat(Side side, int x, int y) {
        if (side == Side.BASE) return EDGE;
        if (side == Side.TOP) return x == 1 || x == 6 ? LEATHER : plaid(x, y);
        boolean front = side == Side.FRONT;
        if (y == 10 || y == 11) {
            if (front && (x == 3 || x == 4)) return y == 10 ? 0xf0c16a : BRASS;
            return y == 10 ? 0x57321f : 0x39211b;
        }
        if (y >= 12) {
            if (!front) return y == 19 ? style.dark : y < 15 ? plaid(x, y) : 0x47312a;
            if (y == 19) return EDGE;
            if (x == 0 || x == 7) return (y & 1) == 1 ? 0xad7944 : EDGE;
            if (y == 18 && x % 2 == 0) return 0xac7746;
            return y == 12 ? 0x5a3426 : LEATHER;
        }
        if (style.name.equals("taiga") && (y < 2 || front && x == 4 && y < 6)) return 0xb74626;
        if (style.name.equals("snow") && (y == 0 || front && x == 3)) return style.trim;
        if (style.name.equals("desert") && y == 0) return style.cap;
        if (front && x >= 1 && x <= 6 && y >= 5) return y == 5 ? EDGE : LEATHER;
        if (front && (x == 1 || x == 6)) return y == 4 ? BRASS : LEATHER;
        if (side == Side.BACK && (x == Math.min(6, 1 + y / 2) || x == Math.max(1, 6 - y / 2))) return LEATHER;
        return plaid(x, y);
    }

    private void hat() {
        box(32, 0, 8, 10, 8, this::headwear);
        if (style.name.equals("savanna")) {
            box(30, 47, 16, 16, 1, (side, x, y) -> {
                if (side != Side.FRONT && side != Side.BACK) return 0;
                int edge = Math.min(Math.min(x, 15 - x), Math.min(y, 15 - y));
                if (edge < 1 || x >= 4 && x < 12 && y >= 4 && y < 12) return 0;
                return edge == 1 ? 0xc68932 : style.cap;
            });
        }
    }

    private int headwear(Side side, int x, int y) {
        if (side == Side.BASE) return 0;
        boolean top = side == Side.TOP, front = side == Side.FRONT;
        if (style.name.equals("jungle")) {
            if (!top && y >= 4) return 0;
            return switch ((x + 2 * y + x / 3) % 5) {
                case 0 -> 0x87ac3c;
                case 1 -> style.trim;
                default -> style.cap;
            };
        }
        if (top) return style.cap;
        return switch (style.name) {
            case "taiga" -> front ? (y < 2 ? style.cap : y < 4 ? style.trim : 0)
                : y < 3 ? style.cap : y < 8 ? (x == 0 || x == 7 || y == 7 ? style.trim : EDGE) : 0;
            case "snow" -> front ? (y < 3 || x == 0 || x == 7 || y == 9 ? style.trim : 0)
                : y < 2 || y > 8 ? style.trim : style.cap;
            case "desert" -> front && y >= 4 ? 0 : y == 2 ? style.trim : y % 3 == 0 ? 0xf4deba : style.cap;
            case "savanna" -> y < 3 ? style.cap : y == 3 ? style.trim : 0;
            case "swamp" -> y < 4 ? (y == 2 ? style.trim : style.cap) : !front && y == 4 && x % 3 == 0 ? style.trim : 0;
            default -> y < 3 ? style.cap : y == 3 ? style.trim : 0;
        };
    }
}
