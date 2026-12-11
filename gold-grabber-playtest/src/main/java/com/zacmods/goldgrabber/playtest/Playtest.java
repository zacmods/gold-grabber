package com.zacmods.goldgrabber.playtest;

import com.zacmods.goldgrabber.core.BoardClock;
import com.zacmods.goldgrabber.core.Bomb;
import com.zacmods.goldgrabber.core.Item;
import com.zacmods.goldgrabber.core.BoardEvent;
import com.zacmods.goldgrabber.core.BoardState;
import com.zacmods.goldgrabber.core.BuiltInLevels;
import com.zacmods.goldgrabber.core.ClassicBrain;
import com.zacmods.goldgrabber.core.Guard;
import com.zacmods.goldgrabber.core.Hole;
import com.zacmods.goldgrabber.core.Level;
import com.zacmods.goldgrabber.core.Move;
import com.zacmods.goldgrabber.core.Rules;
import com.zacmods.goldgrabber.core.Runner;
import com.zacmods.goldgrabber.core.Tile;

import javax.imageio.ImageIO;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.stream.Stream;

/**
 * Desktop playtest for the board rules, no Minecraft needed. Runs the real {@link BoardState}
 * at 20 ticks per second and draws it with smoothing between ticks.
 *
 * <pre>
 *   Arrows / WASD   move and climb        Z or Q   dig left      X or E   dig right
 *   R  restart      N / B  next / previous level      P or Space  pause
 *   T  show secrets (trap bricks and the hidden escape ladder)
 *   + / -  game speed (like the original's speed keys)
 * </pre>
 *
 * Args: none for the built-in levels, or level .txt files / a folder of them.
 * {@code --snapshot out.png} renders one frame of the first level to an image and exits.
 */
public final class Playtest extends JPanel {
    static final int T = 32;
    static final int HUD = 44;

    private final List<Level> levels;
    private final Rules rules = Rules.classic();
    private int index;
    private BoardState board;
    private int attempt;
    private final Deque<Move> heldDirs = new ArrayDeque<>();
    private Move pendingDig;
    private int digBuffer;
    private boolean paused;
    private boolean showSecrets;
    private long lastNanos = System.nanoTime();
    private final BoardClock clock = new BoardClock();

    private Playtest(List<Level> levels) {
        this.levels = levels;
        setFocusable(true);
        setBackground(Color.BLACK);
        load(0);
        addKeyListener(new KeyAdapter() {
            @Override public void keyPressed(KeyEvent e) { onKey(e.getKeyCode(), true); }
            @Override public void keyReleased(KeyEvent e) { onKey(e.getKeyCode(), false); }
        });
        new Timer(1000 / 60, e -> frame()).start();
    }

    /** The board stays frozen until the first key press on each attempt. */
    private boolean started;

    private void load(int i) {
        index = Math.floorMod(i, levels.size());
        Level lv = levels.get(index);
        board = new BoardState(lv, rules, 1000L * index + attempt, new ClassicBrain());
        pendingDig = null;
        digBuffer = 0;
        started = false;
        setPreferredSize(new Dimension(lv.width() * T, lv.height() * T + HUD));
        var window = SwingUtilities.getWindowAncestor(this);
        if (window != null) window.pack();
    }

    private void onKey(int code, boolean down) {
        Move dir = switch (code) {
            case KeyEvent.VK_LEFT, KeyEvent.VK_A -> Move.LEFT;
            case KeyEvent.VK_RIGHT, KeyEvent.VK_D -> Move.RIGHT;
            case KeyEvent.VK_UP, KeyEvent.VK_W -> Move.UP;
            case KeyEvent.VK_DOWN, KeyEvent.VK_S -> Move.DOWN;
            default -> null;
        };
        if (dir != null) {
            heldDirs.remove(dir);
            if (down) heldDirs.push(dir);         // most recent key wins
            return;
        }
        if (!down) return;
        switch (code) {
            case KeyEvent.VK_Z, KeyEvent.VK_Q -> queueDig(Move.DIG_LEFT);
            case KeyEvent.VK_X, KeyEvent.VK_E -> queueDig(Move.DIG_RIGHT);
            case KeyEvent.VK_SPACE, KeyEvent.VK_F -> queueDig(Move.USE);
            case KeyEvent.VK_R -> { attempt++; load(index); }
            case KeyEvent.VK_N -> { attempt = 0; load(index + 1); }
            case KeyEvent.VK_B -> { attempt = 0; load(index - 1); }
            case KeyEvent.VK_P -> paused = !paused;
            case KeyEvent.VK_T -> showSecrets = !showSecrets;
            case KeyEvent.VK_EQUALS, KeyEvent.VK_PLUS, KeyEvent.VK_ADD -> clock.faster();
            case KeyEvent.VK_MINUS, KeyEvent.VK_SUBTRACT -> clock.slower();
            default -> { }
        }
    }

    /** A dig press is remembered for a few ticks, so pressing it mid-step still works. */
    private void queueDig(Move dig) {
        pendingDig = dig;
        digBuffer = 4;
    }

    private Move nextInput() {
        if (digBuffer > 0) {
            digBuffer--;
            return pendingDig;
        }
        return heldDirs.isEmpty() ? Move.NONE : heldDirs.peek();
    }

    private void frame() {
        long now = System.nanoTime();
        long dt = Math.min(now - lastNanos, 250_000_000L);
        lastNanos = now;
        if (!started && (digBuffer > 0 || !heldDirs.isEmpty())) started = true;
        if (!paused) {
            int steps = clock.advance(dt);
            if (!started) steps = 0;    // frozen until the first key, like the original
            for (int i = 0; i < steps; i++) {
                for (BoardEvent ev : board.tick(nextInput())) {
                    if (ev.type() == BoardEvent.Type.DIG_STARTED) digBuffer = 0;
                }
            }
        }
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        Graphics2D g = (Graphics2D) g0;
        double partial = paused ? 1.0 : clock.partial();
        render(g, board, partial, showSecrets, hudText());
    }

    private String hudText() {
        Item held = board.runner().item();
        String head = (index + 1) + "/" + levels.size() + "  " + board.level().title()
                + "   gold: " + board.goldLeft() + "   speed " + clock.percent() + "%"
                + (held == null ? "" : "   holding: " + held.name().toLowerCase());
        String tail = switch (board.status()) {
            case WON -> "CLEARED!  N = next level";
            case LOST -> "CAUGHT!  R = retry";
            case PLAYING -> paused ? "PAUSED"
                    : !started ? (board.level().hint().isEmpty() ? "" : board.level().hint() + "  ") + "(press a key to start)"
                    : board.laddersRevealed() ? "Escape ladder is open: climb to the top!"
                    : board.tickCount() < 200 && !board.level().hint().isEmpty() ? board.level().hint()
                    : "Z/X dig  Space use item  +/- speed  T secrets";
        };
        return head + "\n" + tail;
    }

    // ------------------------------------------------------------------ drawing

    private static final Color SKY_TOP = new Color(0x0b0f1e);
    private static final Color SKY_BOTTOM = new Color(0x1b1438);
    private static final Color BRICK = new Color(0x866043);   // dirt
    private static final Color MORTAR = new Color(0x5c3f2a);  // darker dirt specks
    private static final Color GRASS = new Color(0x5f9f35);
    private static final Color SOLID = new Color(0x6b6f7a);
    private static final Color SOLID_HI = new Color(0x9499a6);
    private static final Color LADDER = new Color(0xd9b26f);
    private static final Color BAR = new Color(0xc9c9c9);
    private static final Color GOLD = new Color(0xf2c230);
    private static final Color GOLD_DARK = new Color(0xa57c10);
    private static final Color RUNNER = new Color(0xe8f4ff);
    private static final Color GUARD = new Color(0xe0433a);
    private static final Color GUARD_TRAPPED = new Color(0x8f2a24);
    private static final Color SECRET = new Color(0xff4fd8);

    static void render(Graphics2D g, BoardState b, double partial, boolean secrets, String hud) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = b.width() * T, h = b.height() * T;
        g.setPaint(new GradientPaint(0, 0, SKY_TOP, 0, h, SKY_BOTTOM));
        g.fillRect(0, 0, w, h);
        g.setColor(new Color(255, 255, 255, 70));
        for (int i = 0; i < 90; i++) {                 // fixed starfield
            int sx = (i * 7919) % w, sy = (i * 104729) % h;
            g.fillRect(sx, sy, 1 + (i % 3 == 0 ? 1 : 0), 1);
        }

        for (int y = 0; y < b.height(); y++) {
            for (int x = 0; x < b.width(); x++) {
                drawCell(g, b, x, y, secrets);
            }
        }

        for (Guard gd : b.guards()) {
            if (gd.state() == Guard.State.DEAD) continue;
            drawGuard(g, gd, partial);
        }
        Runner r = b.runner();
        if (r.isAlive()) drawRunner(g, r, partial);

        g.setColor(new Color(0x10131f));
        g.fillRect(0, h, w, HUD);
        g.setColor(new Color(0x2a3150));
        g.fillRect(0, h, w, 2);
        String[] lines = hud.split("\n", 2);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.MONOSPACED, Font.BOLD, 14));
        g.drawString(lines[0], 10, h + 18);
        if (lines.length > 1) {
            g.setColor(new Color(0xf2c230));
            g.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
            g.drawString(lines[1], 10, h + 36);
        }
    }

    private static void drawCell(Graphics2D g, BoardState b, int x, int y, boolean secrets) {
        int px = x * T, py = y * T;
        Tile t = b.tileAt(x, y);
        Hole hole = b.holeAt(x, y);
        Tile above = y == 0 ? Tile.EMPTY : b.tileAt(x, y - 1);
        boolean grassy = above != Tile.BRICK && above != Tile.TRAP && above != Tile.SOLID;
        switch (t) {
            case BRICK -> {
                if (hole == null) {
                    drawBrick(g, px, py, 0, T);
                    if (grassy) grassTop(g, px, py);
                }
                else switch (hole.phase()) {
                    case DIGGING -> {
                        int gone = (int) Math.round(hole.progress() * T);
                        drawBrick(g, px, py, gone, T);
                    }
                    case OPEN -> drawPit(g, px, py);
                    case FILLING -> {
                        drawPit(g, px, py);
                        int grown = (int) Math.round(hole.progress() * T);
                        drawBrick(g, px, py, T - grown, T);
                    }
                }
            }
            case TRAP -> {
                drawBrick(g, px, py, 0, T);
                if (grassy) grassTop(g, px, py);
                if (secrets) outlineSecret(g, px, py);
            }
            case SOLID -> {
                if (hole != null) {
                    // a pickaxe hole in stone (or in a cobblestone pile)
                    switch (hole.phase()) {
                        case DIGGING -> {
                            drawStone(g, px, py, b.isRock(x, y));
                            g.setColor(new Color(0x140a06));
                            g.fillRect(px, py, T, (int) Math.round(hole.progress() * T));
                        }
                        case OPEN -> drawPit(g, px, py);
                        case FILLING -> {
                            drawPit(g, px, py);
                            int grown = (int) Math.round(hole.progress() * T);
                            var clip = g.getClip();
                            g.clipRect(px, py + T - grown, T, grown);
                            drawStone(g, px, py, b.isRock(x, y));
                            g.setClip(clip);
                        }
                    }
                } else {
                    drawStone(g, px, py, b.isRock(x, y));
                }
            }
            case LADDER -> drawLadder(g, px, py, LADDER);
            case BAR -> {
                g.setColor(BAR);
                g.fillRect(px, py + 4, T, 3);
            }
            case HIDDEN_LADDER -> {
                if (b.laddersRevealed()) drawLadder(g, px, py, LADDER);
                else if (secrets) drawLadder(g, px, py, new Color(0xff, 0x4f, 0xd8, 110));
            }
            case EMPTY -> { }
        }
        if (b.hasGold(x, y)) drawGold(g, px, py);
        Item item = b.itemAt(x, y);
        if (item != null) drawItem(g, item, px, py);
        if (b.portalAt(x, y) != 0) drawPortal(g, px, py, b.portalAt(x, y));
        if (b.webAt(x, y)) drawWeb(g, px, py);
        if (b.honeyAt(x, y)) {
            g.setColor(new Color(235, 160, 30, 200));
            g.fillRect(px, py + T * 2 / 3, T, T / 3);
            g.setColor(new Color(255, 200, 80));
            g.drawLine(px, py + T * 2 / 3, px + T - 1, py + T * 2 / 3);
        }
        Bomb bomb = b.bombAt(x, y);
        if (bomb != null) {
            drawTnt(g, px, py, bomb.fuse() % 8 < 4);
            if (bomb.big()) {
                g.setColor(new Color(0xb00000));
                g.fillRect(px + T / 2 - 3, py + 3, 6, 5);
            }
        }
    }

    private static void drawStone(Graphics2D g, int px, int py, boolean cobble) {
        g.setColor(cobble ? new Color(0x7d7d7d) : SOLID);
        g.fillRect(px, py, T, T);
        if (cobble) {
            g.setColor(new Color(0x5a5a5a));
            for (int i = 0; i < 6; i++) {
                int sx = (i * 13 + 3) % (T - 8), sy = (i * 9 + 5) % (T - 8);
                g.drawRoundRect(px + 2 + sx, py + 2 + sy, 7, 6, 3, 3);
            }
            return;
        }
        g.setColor(SOLID_HI);
        g.fillRect(px, py, T, 3);
        g.fillRect(px, py, 3, T);
        g.setColor(SOLID.darker());
        g.fillRect(px, py + T - 3, T, 3);
        g.fillRect(px + T - 3, py, 3, T);
    }

    private static void drawItem(Graphics2D g, Item item, int px, int py) {
        switch (item) {
            case PICKAXE -> {
                var old = g.getStroke();
                g.setStroke(new BasicStroke(3f));
                g.setColor(new Color(0x8a5a2b));
                g.drawLine(px + 8, py + T - 5, px + T - 9, py + 9);          // handle
                g.setColor(new Color(0xbfc6cf));
                g.drawArc(px + 5, py + 4, T - 10, 14, 20, 140);               // head
                g.setStroke(old);
            }
            case TNT -> drawTnt(g, px, py, false);
            case HONEY -> {
                g.setColor(new Color(0xe8a020));
                g.fillRect(px + 8, py + 10, T - 16, T - 14);
                g.setColor(new Color(0xffd070));
                g.drawRect(px + 8, py + 10, T - 17, T - 15);
            }
            case BIG_TNT -> {
                drawTnt(g, px - 3, py - 3, false);
                g.setColor(new Color(0xb00000));
                g.fillRect(px + T / 2 - 3, py + 2, 6, 5);     // the redstone
            }
            case SLOWNESS -> {
                g.setColor(new Color(0x5a6c9c));
                g.fillOval(px + 9, py + 12, T - 18, T - 14);
                g.setColor(new Color(0xd8d8d8));
                g.fillRect(px + T / 2 - 3, py + 7, 6, 6);
            }
            case COBWEB -> {
                var clip = g.getClip();
                g.clipRect(px + 6, py + 10, T - 12, T - 12);
                drawWeb(g, px, py + 4);
                g.setClip(clip);
            }
            case COBBLESTONE -> {
                g.setColor(new Color(0x8a8a8a));
                g.fillRoundRect(px + 6, py + T - 14, T - 12, 11, 5, 5);
                g.setColor(new Color(0x5a5a5a));
                g.drawRoundRect(px + 6, py + T - 14, T - 12, 11, 5, 5);
            }
        }
    }

    private static void drawTnt(Graphics2D g, int px, int py, boolean flash) {
        int x0 = px + 7, y0 = py + 8, w = T - 14, h = T - 11;
        g.setColor(flash ? Color.WHITE : new Color(0xd8362b));
        g.fillRect(x0, y0, w, h);
        g.setColor(new Color(0xeeeeee));
        g.fillRect(x0, y0 + h / 2 - 3, w, 6);
        g.setColor(Color.BLACK);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 7));
        g.drawString("TNT", x0 + 2, y0 + h / 2 + 3);
    }

    /** Brick occupying rows [top, bottom) of the cell, with mortar lines. */
    private static void drawBrick(Graphics2D g, int px, int py, int top, int bottom) {
        if (top >= bottom) return;
        var clip = g.getClip();
        g.clipRect(px, py + top, T, bottom - top);
        g.setColor(BRICK);
        g.fillRect(px, py, T, T);
        g.setColor(MORTAR);
        for (int i = 0; i < 9; i++) {                 // fixed speckle pattern
            int sx = (i * 11 + 5) % (T - 4), sy = (i * 7 + 3) % (T - 4);
            g.fillRect(px + 2 + sx, py + 2 + sy, 3, 3);
        }
        g.setClip(clip);
    }

    private static void grassTop(Graphics2D g, int px, int py) {
        g.setColor(GRASS);
        g.fillRect(px, py, T, 6);
        for (int i = 0; i < T; i += 4) g.fillRect(px + i, py + 6, 2, 2 + (i * 5 % 3));
    }

    private static void drawPit(Graphics2D g, int px, int py) {
        g.setColor(new Color(0x140a06));
        g.fillRect(px, py, T, T);
        g.setColor(MORTAR);
        g.fillRect(px, py, 2, T);
        g.fillRect(px + T - 2, py, 2, T);
    }

    private static void drawLadder(Graphics2D g, int px, int py, Color c) {
        g.setColor(c);
        g.fillRect(px + 6, py, 3, T);
        g.fillRect(px + T - 9, py, 3, T);
        for (int ry = 4; ry < T; ry += 9) g.fillRect(px + 6, py + ry, T - 12, 3);
    }

    private static void drawGold(Graphics2D g, int px, int py) {
        Polygon bar = new Polygon(
                new int[]{px + 7, px + T - 7, px + T - 11, px + 11},
                new int[]{py + T - 4, py + T - 4, py + T - 14, py + T - 14}, 4);
        g.setColor(GOLD);
        g.fillPolygon(bar);
        g.setColor(GOLD_DARK);
        g.drawPolygon(bar);
    }

    private static void outlineSecret(Graphics2D g, int px, int py) {
        var old = g.getStroke();
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10f, new float[]{4f, 4f}, 0f));
        g.setColor(SECRET);
        g.drawRect(px + 2, py + 2, T - 4, T - 4);
        g.setStroke(old);
    }

    private static void drawRunner(Graphics2D g, Runner r, double partial) {
        int px = (int) Math.round(r.x(partial) * T), py = (int) Math.round(r.y(partial) * T);
        drawFigure(g, px, py, RUNNER, r.facing(), r.x(partial) + r.y(partial));
        if (r.isDigging()) {                            // a little blast toward the dig
            int dir = r.facing();
            g.setColor(new Color(0xffe27a));
            int sx = px + T / 2 + dir * 10;
            g.fillOval(sx + dir * 6 - 3, py + T - 6, 6, 6);
            g.fillOval(sx + dir * 12 - 2, py + T - 2, 4, 4);
        }
    }

    private static void drawGuard(Graphics2D g, Guard gd, double partial) {
        int px = (int) Math.round(gd.x(partial) * T), py = (int) Math.round(gd.y(partial) * T);
        boolean stuck = gd.state() == Guard.State.TRAPPED;
        drawFigure(g, px, py, stuck ? GUARD_TRAPPED : GUARD, gd.facing(), gd.x(partial) + gd.y(partial));
        if (gd.isCarryingGold()) {
            g.setColor(GOLD);
            g.fillRect(px + T / 2 - 4, py - 2, 8, 5);
        }
        if (gd.state() == Guard.State.SNARED) drawWeb(g, px, py);
        if (gd.state() == Guard.State.FROZEN) {
            g.setColor(new Color(150, 210, 255, 130));
            g.fillRect(px + 1, py + 1, T - 2, T - 2);
            g.setColor(new Color(220, 240, 255));
            g.drawRect(px + 1, py + 1, T - 3, T - 3);
        }
    }

    private static void drawWeb(Graphics2D g, int px, int py) {
        g.setColor(new Color(235, 235, 235, 200));
        int cx = px + T / 2, cy = py + T / 2;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            g.drawLine(cx, cy, cx + (int) (Math.cos(a) * T / 2), cy + (int) (Math.sin(a) * T / 2));
        }
        for (int r = 5; r < T / 2; r += 5) g.drawOval(cx - r, cy - r, 2 * r, 2 * r);
    }

    private static void drawPortal(Graphics2D g, int px, int py, int pair) {
        g.setColor(new Color(0x6a2bd6));
        g.fillRoundRect(px + 5, py + 2, T - 10, T - 4, 10, 10);
        g.setColor(new Color(0xc79bff));
        g.drawRoundRect(px + 8, py + 6, T - 16, T - 12, 8, 8);
        g.setColor(Color.WHITE);
        g.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 11));
        g.drawString(String.valueOf(pair), px + T / 2 - 3, py + T / 2 + 4);
    }

    /** Simple stick figure filling one tile; legs swing with distance travelled. */
    private static void drawFigure(Graphics2D g, int px, int py, Color c, int facing, double travel) {
        int cx = px + T / 2;
        g.setColor(c);
        g.fillOval(cx - 5, py + 3, 10, 10);                  // head
        g.fillRoundRect(cx - 4, py + 12, 8, 10, 3, 3);       // body
        int swing = (int) Math.round(Math.sin(travel * Math.PI * 2) * 5);
        g.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(cx - 2, py + 21, cx - 2 - swing, py + T - 2);
        g.drawLine(cx + 2, py + 21, cx + 2 + swing, py + T - 2);
        g.drawLine(cx - 4, py + 14, cx - 9, py + 19 - swing);
        g.drawLine(cx + 4, py + 14, cx + 9, py + 19 + swing);
        g.setStroke(new BasicStroke(1f));
        g.setColor(Color.BLACK);
        g.fillRect(cx + facing * 2 - 1, py + 6, 2, 2);       // eye shows facing
    }

    // ------------------------------------------------------------------ startup

    public static void main(String[] args) throws IOException {
        if (args.length >= 2 && args[0].equals("--snapshot")) {
            snapshot(Path.of(args[1]), args.length >= 3 ? Integer.parseInt(args[2]) : 0);
            return;
        }
        List<Level> levels = args.length == 0 ? builtInLevels() : levelsFrom(args);
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Gold Grabber playtest");
            Playtest p = new Playtest(levels);
            f.add(p);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setResizable(false);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
            p.requestFocusInWindow();
        });
    }

    static List<Level> builtInLevels() {
        return BuiltInLevels.all();
    }

    private static List<Level> levelsFrom(String[] args) throws IOException {
        List<Level> out = new ArrayList<>();
        for (String a : args) {
            Path p = Path.of(a);
            if (Files.isDirectory(p)) {
                try (Stream<Path> files = Files.list(p)) {
                    for (Path f : files.filter(x -> x.toString().endsWith(".txt")).sorted().toList()) {
                        out.add(Level.load(f));
                    }
                }
            } else {
                out.add(Level.load(p));
            }
        }
        if (out.isEmpty()) throw new IOException("no levels found");
        return out;
    }

    /** Headless: play the first level with a short scripted input and save one frame. */
    private static void snapshot(Path out, int scriptTicks) throws IOException {
        Level lv = builtInLevels().get(0);
        BoardState b = new BoardState(lv, Rules.classic(), 0L, new ClassicBrain());
        Move[] script = {Move.LEFT, Move.LEFT, Move.LEFT, Move.LEFT, Move.LEFT, Move.LEFT, Move.LEFT,
                Move.LEFT, Move.LEFT, Move.LEFT, Move.DIG_LEFT};
        for (int i = 0; i < scriptTicks; i++) b.tick(i < script.length ? script[i] : Move.NONE);
        BufferedImage img = new BufferedImage(lv.width() * T, lv.height() * T + HUD, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        render(g, b, 1.0, true, "snapshot after " + scriptTicks + " ticks   gold left: " + b.goldLeft());
        g.dispose();
        ImageIO.write(img, "png", out.toFile());
    }
}
