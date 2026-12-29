package tr.teslay.mod;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import tr.teslay.mod.core.Key;
import tr.teslay.mod.core.Menu;
import tr.teslay.mod.core.Teslay;
//#if MC >= 260100
import net.minecraft.client.gui.GuiGraphicsExtractor;
//#elseif MC >= 12000
import net.minecraft.client.gui.GuiGraphics;
//#elseif MC >= 11600
import com.mojang.blaze3d.vertex.PoseStack;
//#endif
//#if MC < 11900
import net.minecraft.network.chat.TextComponent;
//#endif
//#if MC >= 12109
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//#endif

public final class BotsScreen extends Screen {
    private final Screen parent;
    public final Menu menu = new Menu(Teslay.hub(), this::onClose);

    /** Nothing but the background, for the moments between two worlds. */
    static final class Blank extends Screen {
        Blank() {
            super(words("TeslaY"));
        }

        @Override
        public boolean shouldCloseOnEsc() {
            return false;
        }
    }

    public BotsScreen(Screen parent) {
        super(words("TeslaY"));
        this.parent = parent;
    }

    public static Component words(String text) {
        //#if MC >= 11900
        return Component.literal(text);
        //#else
        return new TextComponent(text);
        //#endif
    }

    @Override
    public void tick() {
        this.menu.tick();
    }

    //#if MC >= 260400
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        super.extractRenderState(graphics);
        this.menu.draw(new Drawing(graphics), this.width, this.height, graphics.mouseX(), graphics.mouseY());
    }
    //#elseif MC >= 260100
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        this.menu.draw(new Drawing(graphics), this.width, this.height, mouseX, mouseY);
    }
    //#elseif MC >= 12000
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        //#if MC < 12002
        this.renderBackground(graphics);
        //#endif
        super.render(graphics, mouseX, mouseY, delta);
        this.menu.draw(new Drawing(graphics), this.width, this.height, mouseX, mouseY);
    }
    //#elseif MC >= 11600
    @Override
    public void render(PoseStack graphics, int mouseX, int mouseY, float delta) {
        this.renderBackground(graphics);
        this.menu.draw(new Drawing(graphics), this.width, this.height, mouseX, mouseY);
    }
    //#else
    @Override
    public void render(int mouseX, int mouseY, float delta) {
        this.renderBackground();
        this.menu.draw(new Drawing(), this.width, this.height, mouseX, mouseY);
    }
    //#endif

    //#if MC >= 12109
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        return event.button() == 0 && this.menu.click(event.x(), event.y());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        this.menu.release();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        //#if MC >= 12111
        return key(event.key(), event.hasControlDownWithQuirk(), event.hasShiftDown());
        //#else
        return key(event.key(), event.hasControlDown(), event.hasShiftDown());
        //#endif
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        this.menu.type(event.codepointAsString());
        return true;
    }
    //#else
    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return button == 0 && this.menu.click(x, y);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        this.menu.release();
        return true;
    }

    @Override
    public boolean keyPressed(int code, int scan, int modifiers) {
        return key(code, hasControlDown(), hasShiftDown());
    }

    @Override
    public boolean charTyped(char letter, int modifiers) {
        this.menu.type(String.valueOf(letter));
        return true;
    }
    //#endif

    private boolean key(int code, boolean control, boolean shift) {
        //#if MC >= 260300
        Key key = Key.sdl(code, control);
        //#else
        Key key = Key.glfw(code, control);
        //#endif
        if (key != null) {
            this.menu.key(key, shift);
        }
        return true;
    }

    @Override
    //#if MC >= 12002
    public boolean mouseScrolled(double x, double y, double sideways, double amount) {
    //#else
    public boolean mouseScrolled(double x, double y, double amount) {
    //#endif
        this.menu.wheel(amount);
        return true;
    }

    @Override
    public void onClose() {
        TeslayMod.show(this.parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
