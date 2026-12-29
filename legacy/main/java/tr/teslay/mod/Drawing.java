package tr.teslay.mod;

import com.mojang.blaze3d.platform.GlStateManager;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.Window;
import net.minecraft.util.Identifier;
import tr.teslay.mod.core.Canvas;
import tr.teslay.mod.core.Raster;

public final class Drawing implements Canvas {
    private static final Map<String, Picture> PICTURES = new HashMap<>();

    /** One picture the graphics card holds. */
    private static final class Picture {
        final Identifier id;
        NativeImageBackedTexture texture;
        int wide;
        int tall;
        long version = -1;

        Picture(String name) {
            this.id = new Identifier("teslay", "drawn/" + name);
        }

        void show(Raster raster) {
            if (this.version == raster.version && this.wide == raster.wide && this.tall == raster.tall) {
                return;
            }
            if (this.wide != raster.wide || this.tall != raster.tall) {
                if (this.texture != null) {
                    MinecraftClient.getInstance().getTextureManager().close(this.id);
                }
                this.wide = raster.wide;
                this.tall = raster.tall;
                this.texture = new NativeImageBackedTexture(this.wide, this.tall);
                MinecraftClient.getInstance().getTextureManager().loadTexture(this.id, this.texture);
            }
            this.version = raster.version;
            System.arraycopy(raster.pixels, 0, this.texture.getPixels(), 0, this.wide * this.tall);
            this.texture.upload();
        }
    }

    @Override
    public int wide() {
        return MinecraftClient.getInstance().width;
    }

    @Override
    public int tall() {
        return MinecraftClient.getInstance().height;
    }

    private static int scale() {
        return new Window(MinecraftClient.getInstance()).getScaleFactor();
    }

    @Override
    public void shade(int color) {
        DrawableHelper.fill(0, 0, wide() / scale() + 1, tall() / scale() + 1, color);
    }

    @Override
    public void show(String name, Raster raster, int x, int y) {
        Picture picture = PICTURES.computeIfAbsent(name, Picture::new);
        picture.show(raster);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlphaTest();
        GlStateManager.color(1, 1, 1, 1);
        MinecraftClient.getInstance().getTextureManager().bindTexture(picture.id);
        GlStateManager.pushMatrix();
        GlStateManager.scale(1f / scale(), 1f / scale(), 1f);
        DrawableHelper.drawTexture(x, y, 0, 0, raster.wide, raster.tall, raster.wide, raster.tall);
        GlStateManager.popMatrix();
        GlStateManager.enableAlphaTest();
        GlStateManager.disableBlend();
    }
}
