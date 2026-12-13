import com.zacmods.goldgrabber.core.*;
public class Watch {
    public static void main(String[] a) {
        BoardState b = new BoardState(BuiltInLevels.load(a[0]), Rules.classic(), 1L, new ClassicBrain());
        int every = Integer.parseInt(a[1]), total = Integer.parseInt(a[2]);
        Move m = a.length > 3 ? Move.valueOf(a[3]) : Move.NONE;
        for (int t = 0; t <= total; t++) {
            if (t % every == 0) {
                System.out.println("t=" + t + " guards=" + b.guards().stream().map(g -> g.tileX() + "," + g.tileY()).toList());
                System.out.print(b.toAscii());
            }
            b.tick(m);
        }
    }
}
