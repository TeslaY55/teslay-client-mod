package tr.teslay.mod;

//#if MC >= 11600
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
//#else
import io.github.prospector.modmenu.api.ModMenuApi;
import java.util.function.Function;
import net.minecraft.client.gui.screens.Screen;
//#endif

public final class ModMenuEntry implements ModMenuApi {
    //#if MC >= 11600
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return BotsScreen::new;
    }
    //#else
    @Override
    public String getModId() {
        return "teslay";
    }

    @Override
    public Function<Screen, ? extends Screen> getConfigScreenFactory() {
        return BotsScreen::new;
    }
    //#endif
}
