package com.regularluigi.rendering;

import com.regularluigi.pickups.PickupType;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.EnumMap;
import javax.imageio.ImageIO;
import static com.regularluigi.GameRules.*;

final class ResourcePack {
    private final EnumMap<PickupType, BufferedImage> icons = new EnumMap<>(PickupType.class);

    int iconCount() { return icons.size(); }

    ResourcePack() {
        for (PickupType type : PickupType.values()) {
            try (InputStream input = ResourcePack.class.getResourceAsStream(
                    "/assets/raven/" + type.icon + ".png")) {
                if (input == null) continue;
                BufferedImage icon = ImageIO.read(input);
                if (icon != null) icons.put(type, icon);
            } catch (IOException failure) {
                System.err.println("Could not load " + type.icon + " artwork: " + failure.getMessage());
            }
        }
    }

    boolean drawIcon(Graphics2D graphics, PickupType type, int x, int y, int size) {
        BufferedImage image = icons.get(type);
        if (image == null) return false;
        Graphics2D pixels = (Graphics2D) graphics.create();
        pixels.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
                RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        pixels.drawImage(image, x, y, size, size, null);
        pixels.dispose();
        return true;
    }
}
