package legaming.tech.litematicacenter.client;

import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;

public class LitematicaCenterClientLogic {
    public static void run(SchematicPlacement placement) {
        Minecraft client = Minecraft.getInstance();
        if (client == null) return;
        
        ClientLevel world = client.level;
        if (world == null) return;
        
        LitematicaSchematic schematic = placement.getSchematic();
        if (schematic == null) return;

        StructureFingerprint fingerprint = StructureFingerprint.Companion.create(schematic);
        if (fingerprint == null) return;

        LocalPlayer player = client.player;
        if (player != null) {
            player.sendSystemMessage(
                Component.literal("[LitematicaCenter] Searching for matching structures in the world...")
                    .withStyle(ChatFormatting.YELLOW)
            );
        }

        StructureScanner.INSTANCE.scanAsync(world, fingerprint, (result) -> {
            client.execute(() -> {
                client.setScreen(new AlignmentConfirmScreen(placement, result.getMatchedOrigin(), result.getMatchedRotation()));
            });
        });
    }
}
