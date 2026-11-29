package wardentools.client;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class ClientActionsHandler {

    public static void openWindScreen() {
        net.minecraft.client.Minecraft.getInstance().setScreen(new wardentools.gui.windscreen.WindJournalScreen());
    }

    public static Player getPlayer() {
        return net.minecraft.client.Minecraft.getInstance().player;
    }
}
