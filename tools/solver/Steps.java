package com.zacmods.goldgrabber.core;

import java.util.Random;

/** Runs Try's step notation, and measures how forgiving a route is. */
public class Steps {
    public static Route follow(Route r, String steps) {
        for (String st : steps.trim().split("\\s+")) step(r, st);
        return r;
    }

    public static void step(Route r, String st) {
        String arg = st.substring(1);
        switch (st.charAt(0)) {
            case 'g' -> r.go(Integer.parseInt(arg));
            case 'e' -> r.enter(Integer.parseInt(arg));
            case 'c' -> r.climb(Integer.parseInt(arg));
            case 'd' -> r.dig(Integer.parseInt(arg));
            case 'u' -> r.use(Integer.parseInt(arg));
            case 'w' -> r.waitTicks(Integer.parseInt(arg));
            case 't' -> r.waitUntil("guard " + arg + " trapped", Route.guardTrapped(Integer.parseInt(arg)));
            case 'k' -> r.drop();
            case 'l' -> r.land();
            case 'b' -> r.waitUntil("the blast", s -> s.bombs().isEmpty());
            case 'F' -> {
                String[] q = arg.split(":");
                int id = Integer.parseInt(q[0]), gx = Integer.parseInt(q[1]), gy = Integer.parseInt(q[2]);
                r.waitUntil("guard at", s -> s.guards().get(id).tileX() == gx && s.guards().get(id).tileY() == gy);
            }
            case 'n' -> {       // n<guard>:<tiles>  wait until that guard is that close on your row
                String[] q = arg.split(":");
                r.waitUntil("guard close", Route.guardWithin(Integer.parseInt(q[0]), Integer.parseInt(q[1])));
            }
            default -> throw new IllegalArgumentException(st);
        }
    }

    /**
     * Steps &lt;level&gt; "&lt;route&gt;" [late=4]: plays the route 400 times as a person would, up to
     * {@code late} ticks slow at every step, with a new respawn seed each time, and prints how many
     * of the tries still win and where the others go wrong.
     */
    public static void main(String[] a) {
        int late = a.length > 2 ? Integer.parseInt(a[2].replace("late=", "")) : 4;
        String[] steps = a[1].trim().split("\\s+");
        int won = 0; int[] lost = new int[steps.length + 1];
        for (int n = 0; n < 400; n++) {
            Random rnd = new Random(n);
            Route r = new Route(new BoardState(BuiltInLevels.load(a[0]), Rules.classic(), n, new ClassicBrain()));
            int i = 0;
            try {
                for (; i < steps.length; i++) {
                    if (i > 0) r.waitTicks(rnd.nextInt(late + 1));
                    step(r, steps[i]);
                }
                r.won();
                won++;
            } catch (Route.Failed f) {
                lost[i]++;
            }
        }
        StringBuilder sb = new StringBuilder(a[0] + ": " + won * 100 / 400 + "% of tries win when up to " + late + " ticks late per step");
        for (int i = 0; i < lost.length; i++) if (lost[i] > 12) sb.append("\n  ").append(lost[i] * 100 / 400).append("% fail at step ").append(i + 1).append(" ").append(i < steps.length ? steps[i] : "end");
        System.out.println(sb);
    }
}
