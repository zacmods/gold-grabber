import com.zacmods.goldgrabber.core.*;
public class GuardChoice { public static void main(String[] a) {
  BoardState b = new BoardState(BuiltInLevels.load(a[0]), Rules.classic(), 1L, new ClassicBrain());
  for (Guard g : b.guards()) System.out.println("guard " + g.tileX()+","+g.tileY()+" -> " + new ClassicBrain().choose(b, g));
  for (int i=0;i<30;i++) b.tick(Move.NONE);
  System.out.print(b.toAscii());
}}
