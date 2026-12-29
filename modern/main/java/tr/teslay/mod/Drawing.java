package tr.teslay.mod;

import com.mojang.blaze3d.platform.NativeImage;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import tr.teslay.mod.core.Canvas;
import tr.teslay.mod.core.Raster;
//#if MC >= 260400
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
//#else
import net.minecraft.client.renderer.texture.DynamicTexture;
//#endif
//#if MC >= 12111
import net.minecraft.resources.Identifier;
//#else
import net.minecraft.resources.ResourceLocation;
//#endif
//#if MC >= 260100
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elseif MC >= 12000
import net.minecraft.client.gui.GuiGraphics;
//#else
import net.minecraft.client.gui.GuiComponent;
//#endif
//#if MC >= 12106 && MC < 260400
import net.minecraft.client.renderer.RenderPipelines;
//#elseif MC >= 12103 && MC < 12106
import net.minecraft.client.renderer.RenderType;
//#elseif MC >= 11500 && MC < 12103
import com.mojang.blaze3d.systems.RenderSystem;
//#elseif MC < 11500
import com.mojang.blaze3d.platform.GlStateManager;
//#endif
//#if MC >= 11700 && MC < 12000
import net.minecraft.client.renderer.GameRenderer;
//#endif
//#if MC >= 11600 && MC < 12000
import com.mojang.blaze3d.vertex.PoseStack;
//#endif

public final class Drawing implements Canvas {
    private static final Map<String, Picture> PICTURES = new HashMap<>();

    //#if MC >= 260100
    private final GuiGraphicsExtractor graphics;

    public Drawing(GuiGraphicsExtractor graphics) {
        this.graphics = graphics;
    }
    //#elseif MC >= 12000
    private final GuiGraphics graphics;

    public Drawing(GuiGraphics graphics) {
        this.graphics = graphics;
    }
    //#elseif MC >= 11600
    private final PoseStack graphics;

    public Drawing(PoseStack graphics) {
        this.graphics = graphics;
    }
    //#endif

    /** One picture the graphics card holds. */
    private static final class Picture {
        //#if MC >= 12111
        final Identifier id;
        //#else
        final ResourceLocation id;
        //#endif
        NativeImage image;
        long version = -1;
        //#if MC >= 260400
        TextureResources texture;
        //#else
        DynamicTexture texture;
        //#endif

        Picture(String name) {
            //#if MC >= 12111
            this.id = Identifier.fromNamespaceAndPath("teslay", "drawn/" + name);
            //#elseif MC >= 12100
            this.id = ResourceLocation.fromNamespaceAndPath("teslay", "drawn/" + name);
            //#else
            this.id = new ResourceLocation("teslay", "drawn/" + name);
            //#endif
        }

        void show(Raster raster) {
            if (this.version == raster.version && this.image.getWidth() == raster.wide && this.image.getHeight() == raster.tall) {
                return;
            }
            this.version = raster.version;
            boolean other = this.image == null || this.image.getWidth() != raster.wide || this.image.getHeight() != raster.tall;
            NativeImage old = this.image;
            if (other) {
                this.image = new NativeImage(raster.wide, raster.tall, false);
            }
            for (int y = 0, at = 0; y < raster.tall; y++) {
                for (int x = 0; x < raster.wide; x++, at++) {
                    int color = raster.pixels[at];
                    //#if MC >= 12103
                    this.image.setPixel(x, y, color);
                    //#else
                    this.image.setPixelRGBA(x, y, color & 0xFF00FF00 | color >>> 16 & 0xFF | (color & 0xFF) << 16);
                    //#endif
                }
            }
            //#if MC >= 260400
            TextureResources before = this.texture;
            this.texture = TextureResources.from2dImage(() -> "TeslaY", this.image);
            Minecraft.getInstance().getTextureManager().registerProvider(this.id, new ExternalTextureProvider(this.texture));
            if (before != null) {
                before.close();
            }
            if (other && old != null) {
                old.close();
            }
            //#else
            if (!other) {
                this.texture.upload();
                return;
            }
            //#if MC >= 12105
            this.texture = new DynamicTexture(() -> "TeslaY", this.image);
            //#else
            this.texture = new DynamicTexture(this.image);
            //#endif
            Minecraft.getInstance().getTextureManager().register(this.id, this.texture);
            //#endif
        }
    }

    @Override
    public int wide() {
        //#if MC >= 11500
        return Minecraft.getInstance().getWindow().getWidth();
        //#else
        return Minecraft.getInstance().window.getWidth();
        //#endif
    }

    @Override
    public int tall() {
        //#if MC >= 11500
        return Minecraft.getInstance().getWindow().getHeight();
        //#else
        return Minecraft.getInstance().window.getHeight();
        //#endif
    }

    private static float scale() {
        //#if MC >= 11500
        return (float) (1 / (double) Minecraft.getInstance().getWindow().getGuiScale());
        //#else
        return (float) (1 / Minecraft.getInstance().window.getGuiScale());
        //#endif
    }

    @Override
    public void shade(int color) {
        int right = (int) Math.ceil(wide() * scale());
        int bottom = (int) Math.ceil(tall() * scale());
        //#if MC >= 12000
        this.graphics.fill(0, 0, right, bottom, color);
        //#elseif MC >= 11600
        GuiComponent.fill(this.graphics, 0, 0, right, bottom, color);
        //#else
        GuiComponent.fill(0, 0, right, bottom, color);
        //#endif
    }

    @Override
    public void show(String name, Raster raster, int x, int y) {
        Picture picture = PICTURES.computeIfAbsent(name, Picture::new);
        picture.show(raster);
        int wide = raster.wide;
        int tall = raster.tall;
        float scale = scale();
        //#if MC >= 12106
        this.graphics.pose().pushMatrix();
        this.graphics.pose().scale(scale, scale);
        //#if MC >= 260400
        this.graphics.blit(GuiPipeline.TEXTURED, picture.id, x, y, 0, 0, wide, tall, wide, tall);
        //#else
        this.graphics.blit(RenderPipelines.GUI_TEXTURED, picture.id, x, y, 0, 0, wide, tall, wide, tall);
        //#endif
        this.graphics.pose().popMatrix();
        //#elseif MC >= 12000
        this.graphics.pose().pushPose();
        this.graphics.pose().scale(scale, scale, 1);
        //#if MC >= 12103
        this.graphics.blit(RenderType::guiTextured, picture.id, x, y, 0, 0, wide, tall, wide, tall);
        //#else
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        this.graphics.blit(picture.id, x, y, 0, 0, wide, tall, wide, tall);
        RenderSystem.disableBlend();
        //#endif
        this.graphics.pose().popPose();
        //#elseif MC < 11500
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        Minecraft.getInstance().getTextureManager().bind(picture.id);
        GlStateManager.color4f(1, 1, 1, 1);
        GlStateManager.pushMatrix();
        GlStateManager.scalef(scale, scale, 1);
        GuiComponent.blit(x, y, 0, 0, wide, tall, wide, tall);
        GlStateManager.popMatrix();
        GlStateManager.disableBlend();
        //#else
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        //#if MC >= 11700
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, picture.id);
        RenderSystem.setShaderColor(1, 1, 1, 1);
        //#else
        Minecraft.getInstance().getTextureManager().bind(picture.id);
        RenderSystem.color4f(1, 1, 1, 1);
        //#endif
        //#if MC >= 11600
        this.graphics.pushPose();
        this.graphics.scale(scale, scale, 1);
        GuiComponent.blit(this.graphics, x, y, 0, 0, wide, tall, wide, tall);
        this.graphics.popPose();
        //#else
        RenderSystem.pushMatrix();
        RenderSystem.scalef(scale, scale, 1);
        GuiComponent.blit(x, y, 0, 0, wide, tall, wide, tall);
        RenderSystem.popMatrix();
        //#endif
        RenderSystem.disableBlend();
        //#endif
    }
}
