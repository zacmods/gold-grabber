import com.zacmods.goldgrabber.core.*;
/** Run a scripted route and print the board at each step (for designing levels). */
public class Try {
    public static void main(String[] a) throws Exception {
        BoardState b = new BoardState(BuiltInLevels.load(a[0]), Rules.classic(), 1L, new ClassicBrain());
        Route r = new Route(b);
        String[] steps = a[1].split(" ");
        for (String st : steps) {
            try {
                Steps.step(r, st);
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
