import com.zacmods.goldgrabber.core.*;
import java.util.function.*;
/** Run a scripted route and print the board at each step (for designing levels). */
public class Try {
    public static void main(String[] a) throws Exception {
        BoardState b = new BoardState(BuiltInLevels.load(a[0]), Rules.classic(), 1L, new ClassicBrain());
        Route r = new Route(b);
        String[] steps = a[1].split(" ");
        for (String st : steps) {
            try {
                char c = st.charAt(0); String arg = st.substring(1);
                switch (c) {
                    case 'g' -> r.go(Integer.parseInt(arg));
                    case 'c' -> r.climb(Integer.parseInt(arg));
                    case 'l' -> r.land();
                    case 'd' -> r.dig(Integer.parseInt(arg));
                    case 'u' -> r.use(Integer.parseInt(arg));
                    case 'w' -> r.waitTicks(Integer.parseInt(arg));
                    case 't' -> r.waitUntil("trapped " + arg, Route.guardTrapped(Integer.parseInt(arg)));
                    case 'k' -> r.drop();
                    case 'e' -> r.enter(Integer.parseInt(arg));
                    case 'b' -> r.waitUntil("blast", s -> s.bombs().isEmpty());
                    case 'F' -> { String[] q = arg.split(":"); int id = Integer.parseInt(q[0]), gx = Integer.parseInt(q[1]), gy = Integer.parseInt(q[2]);
                        r.waitUntil("guard at", s -> s.guards().get(id).tileX() == gx && s.guards().get(id).tileY() == gy); }
                }
            } catch (Route.Failed f) {
                System.out.println("FAILED at " + st + ": " + f.getMessage());
                return;
            }
            System.out.println("after " + st + " tick " + r.ticks() + " status " + b.status() + " gold " + b.goldLeft());
            if (a.length > 2) System.out.print(b.toAscii());
        }
        System.out.print(b.toAscii());
    }
}
