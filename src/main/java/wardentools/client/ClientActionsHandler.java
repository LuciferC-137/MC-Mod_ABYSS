package wardentools.client;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ClientActionsHandler {

    public static void openWindScreen() {
        net.minecraft.client.Minecraft.getInstance().setScreen(new wardentools.gui.windscreen.WindJournalScreen());
    }
}
