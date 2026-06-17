package legaming.tech.litematicacenter.client;

import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import fi.dy.masa.litematica.schematic.LitematicaSchematic;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class LitematicaCenterClientLogic {
    public static void run(SchematicPlacement placement) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client == null) return;
        
        ClientWorld world = client.world;
        if (world == null) return;
        
        LitematicaSchematic schematic = placement.getSchematic();
        if (schematic == null) return;

        StructureFingerprint fingerprint = StructureFingerprint.Companion.create(schematic);
        if (fingerprint == null) return;

        ClientPlayerEntity player = client.player;
        if (player != null) {
            player.sendMessage(
                Text.literal("[LitematicaCenter] Searching for matching structures in the world...")
                    .formatted(Formatting.YELLOW),
                false
            );
        }

        StructureScanner.INSTANCE.scanAsync(world, fingerprint, (result) -> {
            client.execute(() -> {
                client.setScreen(new AlignmentConfirmScreen(placement, result.getMatchedOrigin(), result.getMatchedRotation()));
            });
        });
    }
}
