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
        String exit = System.getProperty("exit");     // door:<wood> | arch | end | beacon: how the exit could look
        Level lv = BuiltInLevels.load(name);
        BoardState s = new BoardState(lv, Rules.classic(), 1, new ClassicBrain());
        Theme theme = Theme.forLevel(name);
        int w = s.width(), h = s.height();

        // Every block: board at z = 0 (y up from the bottom row), backdrop behind.
        Map<Long, String> cube = new HashMap<>();
        List<double[]> sprites = new ArrayList<>();      // x, y, z, size, then the texture name in spriteNames
        List<String> spriteNames = new ArrayList<>();
        for (Backdrop.Block b : Backdrop.build(theme, w, h, name.hashCode())) {
            if (b.deco().name().startsWith("LIGHT_")) {
                lamps.add(new int[] {b.x(), b.y(), b.z(), b.deco().light()});
                continue;
            }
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
                } else if (t == Tile.HIDDEN_LADDER && exit != null) {
                    sprites.add(new double[] {x, wy, 0, 1});
                    spriteNames.add("ladder");
                } else if (t == Tile.BAR) {
                    sprites.add(new double[] {x, wy + 0.38, 0, 0.35});
                    spriteNames.add("iron_chain_bar");
                }
                if (look != null) cube.put(key(x, wy, 0), look);
                if (s.hasGold(x, y) && exit == null) {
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
        List<int[]> exits = new ArrayList<>();
        for (int x = 0; x < w; x++) if (s.tileAt(x, 0) == Tile.HIDDEN_LADDER) exits.add(new int[] {x, h});
        if (exit != null) {
            for (int[] e : exits) {
                int x = e[0], y = e[1];
                String frame = exit.equals("end") ? "end_portal_frame" : icon(theme.solid);
                if (exit.startsWith("door:")) {
                    sprites.add(new double[] {x, y, 0.0, 1, 2});
                    spriteNames.add(exit.substring(5) + "_door");
                } else if (exit.equals("arch") || exit.equals("end")) {
                    for (int k = 0; k < 2; k++) {
                        cube.put(key(x - 1, y + k, 0), frame);
                        cube.put(key(x + 1, y + k, 0), frame);
                    }
                    for (int dx = -1; dx <= 1; dx++) cube.put(key(x + dx, y + 2, 0), frame);
                    sprites.add(new double[] {x, y, -0.2, 1, 2});
                    spriteNames.add(exit.equals("end") ? "@endglow" : "@glow");
                } else if (exit.equals("beacon")) {
                    cube.put(key(x, y, 0), "beacon");
                    sprites.add(new double[] {x, y + 1, -0.1, 0.6, 40});
                    spriteNames.add("@beam");
                }
            }
            if (!exits.isEmpty()) {
                // the runner on his way out, at the top of the ladder
                sprites.add(new double[] {exits.get(0)[0], h - 1 + 0.05, 0.1, 0.9});
                spriteNames.add("@runner");
            }
        } else {
            sprites.add(new double[] {s.runner().tileX(), h - 1 - s.runner().tileY() + 0.05, 0.1, 0.9});
            spriteNames.add("@runner");
        }
        sprites.add(new double[0]);
        spriteNames.add("");
        for (Guard g : s.guards()) {
            sprites.add(new double[] {g.tileX(), h - 1 - g.tileY() + 0.05, 0.1, 0.9});
            spriteNames.add("@guard");
        }

        // The camera, as in BoardCamera.
        double tanHalf = Math.tan(Math.toRadians(FOV) / 2), aspect = W / (double) H;
        double dist = Math.max((h / 2.0 + 1.5) / tanHalf, (w / 2.0 + 1.0) / (tanHalf * aspect)) * zoom;
        double[] c = {w / 2.0, h / 2.0 + Double.parseDouble(System.getProperty("lift", "0")), 0.5};
        double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
        double[] eye = {c[0] + Math.sin(ry) * Math.cos(rp) * dist, c[1] + Math.sin(rp) * dist, c[2] + Math.cos(ry) * Math.cos(rp) * dist};
        double[] f = norm(sub(c, eye));
        double[] r = norm(cross(f, new double[] {0, 1, 0}));
        double[] u = cross(r, f);
        double focal = (H / 2.0) / tanHalf;
        Cam cam = new Cam(eye, f, r, u, focal);
        mode = System.getProperty("mode", "light");
        if (mode.equals("light")) light = light(cube, sprites, spriteNames, w, h, Integer.getInteger("fill", 5));
        String hz = System.getProperty("haze");
        if (hz != null) {
            String[] c3 = hz.split(",");
            haze = new double[] {Integer.parseInt(c3[0]), Integer.parseInt(c3[1]), Integer.parseInt(c3[2]), Double.parseDouble(c3.length > 3 ? c3[3] : "0.75")};
        }

        for (int[] e : exits) {
            double[][] p = cam.project(new double[][] {{e[0] + 0.5, e[1] + 1, 0.5}});
            if (p != null) System.out.println("exit " + (int) p[0][0] + " " + (int) p[0][1]);
        }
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
                list.add(new Face(p, texture(e.getValue() + which, shade[d] * bright(x + n[0], y + n[1], z + n[2]), hazeAt(z)), len(toEye)));
            }
        }
        for (int i = 0; i < sprites.size(); i++) {
            double[] sp = sprites.get(i);
            if (sp.length == 0) continue;
            double hw = sp[3] / 2, hh = (sp.length > 4 ? sp[4] : sp[3]) / 2;
            double cx = sp[0] + 0.5, cy = sp[1] + (sp.length > 4 ? hh : 0.5), cz = sp[2] + 0.55;
            if (sp.length > 4) cx = sp[0] + hw + (1 - sp[3]) / 2 - 0.0;
            double[][] q = {{cx - hw, cy + hh, cz}, {cx + hw, cy + hh, cz}, {cx - hw, cy - hh, cz}};
            double[][] p = cam.project(q);
            if (p == null) continue;
            String sn = spriteNames.get(i);
            double sb = sn.startsWith("@glow") || sn.contains("lantern") || sn.contains("bulb") ? 1 : bright((int) Math.floor(sp[0]), (int) Math.floor(sp[1] + 0.5), (int) Math.floor(sp[2]));
            list.add(new Face(p, tinted(sprite(sn), sb, hazeAt((int) Math.floor(sp[2]))), len(sub(eye, new double[] {cx, cy, cz})) - 0.3));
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

    static String mode = "current";
    /** Invisible light blocks: x, y, z, level. */
    static final List<int[]> lamps = new ArrayList<>();
    static Map<Long, Integer> light;
    static double[] haze;

    /** How bright a face lit from this air cell looks: Minecraft's light curve and warm block light. */
    static double bright(int x, int y, int z) {
        if (light == null) return 1;
        int l = light.getOrDefault(key(x, y, z), 0);
        double f = l / 15.0;
        double dark = f / (4 - 3 * f), brightCurve = 1 - Math.pow(1 - f, 4);
        return Math.round((0.03 + 0.97 * (dark + brightCurve) / 2) * 24) / 24.0;
    }

    static double hazeAt(int z) {
        if (haze == null || z >= 0) return 0;
        return Math.round(Math.min(1, Math.max(0, (-z - 1) / 16.0)) * haze[3] * 12) / 12.0;
    }

    static int mix(int c, double b, double hz, int ch) {
        double v = c * b;
        if (haze != null) v = v * (1 - hz) + haze[ch] * hz;
        return (int) Math.max(0, Math.min(255, v));
    }

    static BufferedImage tinted(BufferedImage src, double b, double hz) {
        if (b >= 0.999 && hz == 0) return src;
        String k = System.identityHashCode(src) + "#" + b + "#" + hz;
        BufferedImage t = tex.get(k);
        if (t != null) return t;
        t = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < src.getHeight(); y++) {
            for (int x = 0; x < src.getWidth(); x++) {
                int p = src.getRGB(x, y);
                double bb = b;
                int rr = mix((p >> 16) & 255, bb, hz, 0), gg = mix((p >> 8) & 255, warm(bb, 1), hz, 1), bl = mix(p & 255, warm(bb, 2), hz, 2);
                t.setRGB(x, y, (p & 0xFF000000) | (rr << 16) | (gg << 8) | bl);
            }
        }
        tex.put(k, t);
        return t;
    }

    /** Minecraft's block light is warm: green and blue fall off faster in the dark. */
    static double warm(double b, int ch) {
        if (light == null) return b;
        return ch == 1 ? b * ((b * 0.6 + 0.4) * 0.6 + 0.4) : b * (b * b * 0.6 + 0.4);
    }

    /**
     * Block light as Minecraft spreads it: from each source, one level less per step through
     * anything that isn't a full block (two less through leaves).
     */
    static Map<Long, Integer> light(Map<Long, String> cube, List<double[]> sprites, List<String> names, int w, int h, int fill) {
        Map<Long, Integer> lv = new HashMap<>();
        java.util.ArrayDeque<long[]> q = new java.util.ArrayDeque<>();
        java.util.function.BiConsumer<Long, Integer> src = (k, l) -> {
            if (lv.getOrDefault(k, -1) < l) { lv.put(k, l); q.add(new long[] {k, l}); }
        };
        for (Backdrop.Block b : Backdrop.boardLights(w, h)) src.accept(key(b.x(), b.y(), b.z()), b.deco().light());
        for (int[] l : lamps) src.accept(key(l[0], l[1], l[2]), l[3]);
        for (int i = 0; i < sprites.size(); i++) {
            double[] sp = sprites.get(i);
            if (sp.length == 0) continue;
            String n = names.get(i);
            int l = n.equals("soul_lantern") ? 10 : n.equals("lantern") || n.equals("copper_bulb") ? 15 : 0;
            if (l > 0) src.accept(key((int) sp[0], (int) Math.floor(sp[1] + 0.5), (int) sp[2]), l);
        }
        for (Map.Entry<Long, String> e : cube.entrySet()) {
            if (e.getValue().equals("copper_bulb")) {
                long k = e.getKey();
                for (int[] d : new int[][] {{0, 0, 1}, {0, 1, 0}, {0, -1, 0}, {1, 0, 0}, {-1, 0, 0}}) src.accept(key(kx(k) + d[0], ky(k) + d[1], kz(k) + d[2]), 14);
            }
        }
        int[][] dirs = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        while (!q.isEmpty()) {
            long[] c = q.poll();
            long k = c[0];
            int l = (int) c[1];
            if (lv.get(k) != l) continue;
            int x = kx(k), y = ky(k), z = kz(k);
            if (x < -40 || x > w + 40 || y < -12 || y > h + 20 || z < -24 || z > 4) continue;
            for (int[] d : dirs) {
                long nk = key(x + d[0], y + d[1], z + d[2]);
                String b = cube.get(nk);
                if (b != null && !b.contains("leaves") && !b.equals("glass")) continue;
                int nl = l - (b != null ? 2 : 1);
                if (nl > lv.getOrDefault(nk, 0)) { lv.put(nk, nl); q.add(new long[] {nk, nl}); }
            }
        }
        return lv;
    }

    static BufferedImage texture(String name, double shade, double hz) throws Exception {
        return tinted(texture(name, shade), 1, hz);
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
        if (name.equals("@glow") || name.equals("@endglow") || name.equals("@beam")) {
            boolean beam = name.equals("@beam"), end = name.equals("@endglow");
            int tw = 32, th = beam ? 640 : 64;
            t = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
            Random rnd = new Random(3);
            for (int y = 0; y < th; y++) {
                for (int x = 0; x < tw; x++) {
                    double dx = (x - tw / 2.0) / (tw / 2.0), dy = beam ? 0 : (y - th / 2.0) / (th / 2.0);
                    double a = Math.max(0, 1 - Math.sqrt(dx * dx * (beam ? 1.6 : 1) + dy * dy * 0.6));
                    if (beam) a *= Math.max(0, 1 - y / (double) th * 0.15) * 0.85;
                    int r, g, b;
                    if (end) {
                        boolean star = rnd.nextDouble() < 0.04;
                        r = star ? 200 : 10; g = star ? 255 : 40; b = star ? 230 : 50;
                        a = Math.min(1, 0.95);
                    } else if (beam) {
                        r = 255; g = 250; b = 215;
                    } else {
                        r = 255; g = 225; b = 120;
                        a = Math.min(1, a * 1.3);
                    }
                    t.setRGB(x, y, ((int) (a * 255) << 24) | (r << 16) | (g << 8) | b);
                }
            }
        } else if (name.startsWith("@")) {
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
            if (name.endsWith("_door")) {
                int x0 = 99, x1 = -1, y0 = 99, y1 = -1;
                for (int y = 0; y < t.getHeight(); y++) {
                    for (int x = 0; x < t.getWidth(); x++) {
                        if ((t.getRGB(x, y) >>> 24) > 0) {
                            x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
                        }
                    }
                }
                t = t.getSubimage(x0, y0, x1 - x0 + 1, y1 - y0 + 1);
            }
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
