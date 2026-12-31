package com.example.dragonmaid.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.ARGB;

/** Compose the dragon's armor as a reloadable texture. The texture manager owns the GPU lifetime. */
final class ManagedLayeredTexture extends ReloadableTexture {
    record Layer(Identifier texture, int color) { }
    private final List<Layer> layers;

    ManagedLayeredTexture(Identifier id, List<Layer> layers) {
        super(id);
        if (layers.isEmpty()) throw new IllegalArgumentException("Empty armor layer list");
        this.layers = List.copyOf(layers);
    }

    @Override public TextureContents loadContents(ResourceManager resources) throws IOException {
        NativeImage target = readLayer(resources, layers.getFirst());
        try {
            for (int i = 1; i < layers.size(); i++) {
                try (NativeImage layer = readLayer(resources, layers.get(i))) {
                    int width = Math.min(target.getWidth(), layer.getWidth());
                    int height = Math.min(target.getHeight(), layer.getHeight());
                    for (int y = 0; y < height; y++) {
                        for (int x = 0; x < width; x++) {
                            int pixel = layer.getPixel(x, y);
                            if (ARGB.alpha(pixel) != 0) target.setPixel(x, y, over(pixel, target.getPixel(x, y)));
                        }
                    }
                }
            }
            return new TextureContents(target, null);
        } catch (IOException | RuntimeException | Error failure) {
            target.close();
            throw failure;
        }
    }

    private static int over(int foreground, int background) {
        int fg = ARGB.alpha(foreground);
        if (fg == 255 || ARGB.alpha(background) == 0) return foreground;
        int bg = (ARGB.alpha(background) * (255 - fg) + 127) / 255;
        int alpha = fg + bg;
        return ARGB.color(alpha,
                (ARGB.red(foreground) * fg + ARGB.red(background) * bg) / alpha,
                (ARGB.green(foreground) * fg + ARGB.green(background) * bg) / alpha,
                (ARGB.blue(foreground) * fg + ARGB.blue(background) * bg) / alpha);
    }

    private static NativeImage readLayer(ResourceManager resources, Layer layer) throws IOException {
        try (InputStream stream = resources.open(layer.texture())) {
            NativeImage image = NativeImage.read(stream);
            if (layer.color() == 0xFFFFFF) return image;
            try (image) {
                return image.mappedCopy(pixel -> {
                    if (ARGB.alpha(pixel) == 0 || Math.min(ARGB.red(pixel), Math.min(ARGB.green(pixel), ARGB.blue(pixel))) < 112) return pixel;
                    return ARGB.multiply(pixel, layer.color() | 0xFF000000);
                });
            }
        }
    }
}
