package tr.teslay.mod;

import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import tr.teslay.mod.core.Key;
import tr.teslay.mod.core.Menu;
import tr.teslay.mod.core.Teslay;

public final class BotsScreen extends Screen {
    private final Screen parent;
    public final Menu menu = new Menu(Teslay.hub(), this::close);

    public BotsScreen(Screen parent) {
        this.parent = parent;
    }

    public void close() {
        TeslayMod.show(this.parent);
    }

    @Override
    public void init() {
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void removed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public void tick() {
        this.menu.tick();
    }

    @Override
    public void render(int mouseX, int mouseY, float delta) {
        this.renderBackground();
        this.menu.draw(new Drawing(), this.width, this.height, mouseX, mouseY);
    }

    @Override
    public void mouseClicked(int x, int y, int button) {
        if (button == 0) {
            this.menu.click(x, y);
        }
    }

    @Override
    protected void mouseReleased(int x, int y, int button) {
        this.menu.release();
    }

    @Override
    protected void keyPressed(char letter, int code) {
        Key key = Key.lwjgl2(code, hasControlDown());
        if (key != null) {
            this.menu.key(key, hasShiftDown());
        } else if (letter >= ' ' && letter != 127) {
            this.menu.type(String.valueOf(letter));
        }
    }

    @Override
    public void handleInput() {
        while (Mouse.isCreated() && Mouse.next()) {
            int turned = Mouse.getEventDWheel();
            int x = Mouse.getEventX() * this.width / this.client.width;
            if (turned != 0) {
                this.menu.wheel(Integer.signum(turned));
            } else if (Mouse.getEventButtonState()) {
                mouseClicked(x, this.height - Mouse.getEventY() * this.height / this.client.height - 1, Mouse.getEventButton());
            } else if (Mouse.getEventButton() == 0) {
                this.menu.release();
            }
        }
        while (Keyboard.isCreated() && Keyboard.next()) {
            char letter = Keyboard.getEventCharacter();
            if (Keyboard.getEventKeyState() || Keyboard.getEventKey() == 0 && letter >= ' ') {
                keyPressed(letter, Keyboard.getEventKey());
            }
        }
    }

    @Override
    public boolean shouldPauseGame() {
        return false;
    }
}
