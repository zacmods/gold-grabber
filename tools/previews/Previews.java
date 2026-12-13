package com.zacmods.goldgrabber.playtest;

import com.zacmods.goldgrabber.core.*;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Renders every built-in level whose name starts with a prefix (e.g. w5) to PNGs, as the playtest draws them. */
public class Previews {
    public static void main(String[] a) throws Exception {
        String out = a[0], prefix = a.length > 1 ? a[1] : "";
        for (String name : BuiltInLevels.NAMES) {
            if (!name.startsWith(prefix)) continue;
            Level lv = BuiltInLevels.load(name);
            BoardState b = new BoardState(lv, Rules.classic(), 0L, GuardBrain.IDLE);
            BufferedImage img = new BufferedImage(b.width() * Playtest.T, b.height() * Playtest.T + Playtest.HUD,
                    BufferedImage.TYPE_INT_RGB);
            Graphics2D g = img.createGraphics();
            Playtest.render(g, b, 1.0, false, name + "  " + lv.title() + "\n" + lv.hint());
            g.dispose();
            ImageIO.write(img, "png", new File(out + "/" + name + ".png"));
        }
    }
}
