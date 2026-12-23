package com.zacmods.goldgrabber.tools;

import com.zacmods.goldgrabber.core.Backdrop;
import com.zacmods.goldgrabber.core.BoardLook;
import com.zacmods.goldgrabber.core.BoardState;
import com.zacmods.goldgrabber.core.BuiltInLevels;
import com.zacmods.goldgrabber.core.ClassicBrain;
import com.zacmods.goldgrabber.core.Deco;
import com.zacmods.goldgrabber.core.Guard;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.core.Rules;
import com.zacmods.goldgrabber.core.Theme;
import com.zacmods.goldgrabber.core.Tile;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import javax.imageio.ImageIO;

/**
 * A rough picture of a board in the game, with its world's blocks and backdrop, seen from the
 * player's camera. Not Minecraft's renderer: flat faces from block icons, painter's order, full
 * brightness (players have night vision on boards). Good enough to judge layout and colours.
 *
 * <pre>java LookPreview faces-dir out.png level-name [yaw pitch zoom]</pre>
 */
public final class LookPreview {
    static final int W = 1366, H = 768;
    static final double FOV = 70;
    static String faces;
    static final Map<String, BufferedImage> tex = new HashMap<>();

    record Face(double[][] pts, BufferedImage img, double depth) {
    }

    public static void main(String[] a) throws Exception {
        faces = a[0];
        String name = a[2];
        double yaw = a.length > 3 ? Double.parseDouble(a[3]) : 0;
        double pitch = a.length > 4 ? Double.parseDouble(a[4]) : 8;
        double zoom = a.length > 5 ? Double.parseDouble(a[5]) : 1;
        Level lv = BuiltInLevels.load(name);
        BoardState s = new BoardState(lv, Rules.classic(), 1, new ClassicBrain());
        Theme theme = Theme.forLevel(name);
        int w = s.width(), h = s.height();

        // Every block: board at z = 0 (y up from the bottom row), backdrop behind.
        Map<Long, String> cube = new HashMap<>();
        List<double[]> sprites = new ArrayList<>();      // x, y, z, size, then the texture name in spriteNames
        List<String> spriteNames = new ArrayList<>();
        for (Backdrop.Block b : Backdrop.build(theme, w, h, name.hashCode())) {
            if (b.deco().thin()) {
                if (b.deco() == Deco.GLASS) continue;
                sprites.add(new double[] {b.x(), b.y(), b.z(), 1});
                spriteNames.add(icon(b.deco()));
            } else {
                cube.put(key(b.x(), b.y(), b.z()), icon(b.deco()));
            }
        }
        boolean[][] hollow = BoardLook.hollow(s);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int wy = h - 1 - y;
                Tile t = s.tileAt(x, y);
                String look = null;
                if (s.isRock(x, y)) look = "cobblestone";
                else if (t == Tile.SOLID) look = hollow[y][x] ? null : icon(theme.solid);
                else if (t == Tile.BRICK || t == Tile.TRAP) {
                    Tile above = y == 0 ? Tile.EMPTY : s.tileAt(x, y - 1);
                    boolean covered = above == Tile.BRICK || above == Tile.TRAP || above == Tile.SOLID;
                    look = icon(covered ? theme.dig : theme.digTop);
                } else if (t == Tile.LADDER) {
                    sprites.add(new double[] {x, wy, 0, 1});
                    spriteNames.add("ladder");
                } else if (t == Tile.BAR) {
                    sprites.add(new double[] {x, wy + 0.38, 0, 0.35});
                    spriteNames.add("iron_chain_bar");
                }
                if (look != null) cube.put(key(x, wy, 0), look);
                if (s.hasGold(x, y)) {
                    sprites.add(new double[] {x, wy - 0.2, 0.1, 0.4});
                    spriteNames.add("gold_block");
                }
                if (s.itemAt(x, y) != null) {
                    sprites.add(new double[] {x, wy - 0.15, 0.1, 0.55});
                    spriteNames.add(switch (s.itemAt(x, y)) {
                        case TNT, BIG_TNT -> "tnt";
                        case COBWEB -> "cobweb";
                        case HONEY -> "honey_block";
                        case PICKAXE -> "iron_pickaxe";
                        case SLOWNESS -> "splash_potion";
                        default -> "cobblestone";
                    });
                }
            }
        }
        sprites.add(new double[] {s.runner().tileX(), h - 1 - s.runner().tileY() + 0.05, 0.1, 0.9});
        spriteNames.add("@runner");
        for (Guard g : s.guards()) {
            sprites.add(new double[] {g.tileX(), h - 1 - g.tileY() + 0.05, 0.1, 0.9});
            spriteNames.add("@guard");
        }

        // The camera, as in BoardCamera.
        double tanHalf = Math.tan(Math.toRadians(FOV) / 2), aspect = W / (double) H;
        double dist = Math.max((h / 2.0 + 1.5) / tanHalf, (w / 2.0 + 1.0) / (tanHalf * aspect)) * zoom;
        double[] c = {w / 2.0, h / 2.0, 0.5};
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        double[] eye = {c[0] + Math.sin(ry) * Math.cos(rp) * dist, c[1] + Math.sin(rp) * dist, c[2] + Math.cos(ry) * Math.cos(rp) * dist};
        double[] f = norm(sub(c, eye));
        double[] r = norm(cross(f, new double[] {0, 1, 0}));
        double[] u = cross(r, f);
        double focal = (H / 2.0) / tanHalf;
        Cam cam = new Cam(eye, f, r, u, focal);

        List<Face> list = new ArrayList<>();
        int[][] dirs = {{0, 0, 1}, {0, 0, -1}, {1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
        double[] shade = {0.8, 0.8, 0.6, 0.6, 1.0, 0.5};
        for (Map.Entry<Long, String> e : cube.entrySet()) {
            int x = kx(e.getKey()), y = ky(e.getKey()), z = kz(e.getKey());
            for (int d = 0; d < 6; d++) {
                int[] n = dirs[d];
                if (cube.containsKey(key(x + n[0], y + n[1], z + n[2]))) continue;
                double[] fc = {x + 0.5 + n[0] * 0.5, y + 0.5 + n[1] * 0.5, z + 0.5 + n[2] * 0.5};
                double[] toEye = sub(eye, fc);
                if (toEye[0] * n[0] + toEye[1] * n[1] + toEye[2] * n[2] <= 0) continue;
                double[][] q = quad(x, y, z, d);
                double[][] p = cam.project(q);
                if (p == null) continue;
                String which = d == 4 ? "_top" : d == 5 ? "_top" : "_side";
                list.add(new Face(p, texture(e.getValue() + which, shade[d]), len(toEye)));
            }
        }
        for (int i = 0; i < sprites.size(); i++) {
            double[] sp = sprites.get(i);
            double hs = sp[3] / 2;
            double cx = sp[0] + 0.5, cy = sp[1] + 0.5, cz = sp[2] + 0.55;
            double[][] q = {{cx - hs, cy + hs, cz}, {cx + hs, cy + hs, cz}, {cx - hs, cy - hs, cz}};
            double[][] p = cam.project(q);
            if (p == null) continue;
            list.add(new Face(p, sprite(spriteNames.get(i)), len(sub(eye, new double[] {cx, cy, cz})) - 0.3));
        }
        list.sort((p, q) -> Double.compare(q.depth, p.depth));

        BufferedImage out = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setColor(new Color(0, 0, 0));
        g.fillRect(0, 0, W, H);
        Random stars = new Random(7);
        for (int i = 0; i < 500; i++) {
            int b = 120 + stars.nextInt(135);
            g.setColor(new Color(b, b, b));
            g.fillRect(stars.nextInt(W), stars.nextInt(H), 1 + stars.nextInt(2) / 1, 1);
        }
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        for (Face fc : list) {
            double[][] p = fc.pts;
            int tw = fc.img.getWidth(), th = fc.img.getHeight();
            // grow the quad a little so neighbouring faces meet without cracks
            double mx = (p[1][0] + p[2][0]) / 2, my = (p[1][1] + p[2][1]) / 2, k = 1.03;
            double[][] q = new double[3][2];
            for (int i = 0; i < 3; i++) {
                q[i][0] = mx + (p[i][0] - mx) * k;
                q[i][1] = my + (p[i][1] - my) * k;
            }
            AffineTransform at = new AffineTransform((q[1][0] - q[0][0]) / tw, (q[1][1] - q[0][1]) / tw,
                    (q[2][0] - q[0][0]) / th, (q[2][1] - q[0][1]) / th, q[0][0], q[0][1]);
            g.drawImage(fc.img, at, null);
        }
        g.dispose();
        ImageIO.write(out, "png", new File(a[1]));
    }

    /** The face's corners: top-left, top-right, bottom-left as seen from outside. */
    static double[][] quad(int x, int y, int z, int d) {
        return switch (d) {
            case 0 -> new double[][] {{x, y + 1, z + 1}, {x + 1, y + 1, z + 1}, {x, y, z + 1}};
            case 1 -> new double[][] {{x + 1, y + 1, z}, {x, y + 1, z}, {x + 1, y, z}};
            case 2 -> new double[][] {{x + 1, y + 1, z + 1}, {x + 1, y + 1, z}, {x + 1, y, z + 1}};
            case 3 -> new double[][] {{x, y + 1, z}, {x, y + 1, z + 1}, {x, y, z}};
            case 4 -> new double[][] {{x, y + 1, z}, {x + 1, y + 1, z}, {x, y + 1, z + 1}};
            default -> new double[][] {{x, y, z + 1}, {x + 1, y, z + 1}, {x, y, z}};
        };
    }

    record Cam(double[] eye, double[] f, double[] r, double[] u, double focal) {
        double[][] project(double[][] q) {
            double[][] out = new double[q.length][2];
            for (int i = 0; i < q.length; i++) {
                double[] v = sub(q[i], eye);
                double depth = dot(v, f);
                if (depth < 0.2) return null;
                out[i][0] = W / 2.0 + dot(v, r) / depth * focal;
                out[i][1] = H / 2.0 - dot(v, u) / depth * focal;
            }
            return out;
        }
    }

    static String icon(Deco d) {
        String n = d.name().toLowerCase();
        for (String suf : new String[] {"_x", "_hanging", "_lit"}) if (n.endsWith(suf)) n = n.substring(0, n.length() - suf.length());
        return n;
    }

    static BufferedImage texture(String name, double shade) throws Exception {
        String k = name + "@" + shade;
        BufferedImage t = tex.get(k);
        if (t != null) return t;
        BufferedImage src = ImageIO.read(new File(faces, name + ".png"));
        t = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < 16; y++) {
            for (int x = 0; x < 16; x++) {
                int p = src.getRGB(x, y);
                int al = (p >>> 24), rr = (int) (((p >> 16) & 255) * shade), gg = (int) (((p >> 8) & 255) * shade), bb = (int) ((p & 255) * shade);
                if (al < 128) {
                    al = 255;       // leaves: fill the gaps darker, as Fast graphics does
                    rr = 30; gg = 50; bb = 20;
                }
                t.setRGB(x, y, (al << 24) | (rr << 16) | (gg << 8) | bb);
            }
        }
        tex.put(k, t);
        return t;
    }

    static BufferedImage sprite(String name) throws Exception {
        BufferedImage t = tex.get("#" + name);
        if (t != null) return t;
        if (name.startsWith("@")) {
            t = new BufferedImage(8, 16, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = t.createGraphics();
            boolean guard = name.equals("@guard");
            g.setColor(guard ? new Color(70, 120, 60) : new Color(200, 160, 120));
            g.fillRect(2, 0, 4, 4);
            g.setColor(guard ? new Color(40, 90, 150) : new Color(40, 170, 190));
            g.fillRect(1, 4, 6, 6);
            g.setColor(new Color(60, 50, 120));
            g.fillRect(2, 10, 4, 6);
            g.dispose();
        } else if (name.equals("iron_chain_bar")) {
            t = new BufferedImage(16, 4, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = t.createGraphics();
            g.setColor(new Color(70, 75, 90));
            g.fillRect(0, 1, 16, 2);
            g.dispose();
        } else {
            t = ImageIO.read(new File(faces, name + "_sprite.png"));
        }
        tex.put("#" + name, t);
        return t;
    }

    static long key(int x, int y, int z) {
        return ((long) (x + 1024) << 32) | ((long) (y + 1024) << 12) | (z + 1024);
    }

    static int kx(long k) { return (int) (k >>> 32) - 1024; }
    static int ky(long k) { return (int) ((k >>> 12) & 0xFFFFF) - 1024; }
    static int kz(long k) { return (int) (k & 0xFFF) - 1024; }
    static double[] sub(double[] a, double[] b) { return new double[] {a[0] - b[0], a[1] - b[1], a[2] - b[2]}; }
    static double dot(double[] a, double[] b) { return a[0] * b[0] + a[1] * b[1] + a[2] * b[2]; }
    static double len(double[] a) { return Math.sqrt(dot(a, a)); }
    static double[] norm(double[] a) { double l = len(a); return new double[] {a[0] / l, a[1] / l, a[2] / l}; }
    static double[] cross(double[] a, double[] b) {
        return new double[] {a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]};
    }
}
