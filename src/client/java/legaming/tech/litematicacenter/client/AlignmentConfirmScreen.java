package legaming.tech.litematicacenter.client;

import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FormattedCharSequence;
import java.util.List;

public class AlignmentConfirmScreen extends Screen {

    private final SchematicPlacement placement;
    private final BlockPos matchedOrigin;
    private final Rotation matchedRotation;

    public AlignmentConfirmScreen(SchematicPlacement placement, BlockPos matchedOrigin, Rotation matchedRotation) {
        super(Component.literal("Automatic Alignment"));
        this.placement = placement;
        this.matchedOrigin = matchedOrigin;
        this.matchedRotation = matchedRotation;
    }

    @Override
    protected void init() {
        super.init();

        int buttonWidth = 100;
        int buttonHeight = 20;
        int spacing = 20;

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Add "Yes" button
        this.addRenderableWidget(
            Button.builder(Component.literal("Yes"), (button) -> {
                // Apply the alignment
                LitematicaHelper.INSTANCE.alignPlacement(this.placement, this.matchedOrigin, this.matchedRotation);
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.sendSystemMessage(
                        Component.literal("[LitematicaCenter] Schematic aligned successfully!")
                            .withStyle(ChatFormatting.GREEN)
                    );
                }
                this.onClose();
            })
            .bounds(centerX - buttonWidth - spacing / 2, centerY + 20, buttonWidth, buttonHeight)
            .build()
        );

        // Add "No" button
        this.addRenderableWidget(
            Button.builder(Component.literal("No"), (button) -> {
                if (this.minecraft != null && this.minecraft.player != null) {
                    this.minecraft.player.sendSystemMessage(
                        Component.literal("[LitematicaCenter] Alignment canceled.")
                            .withStyle(ChatFormatting.RED)
                    );
                }
                this.onClose();
            })
            .bounds(centerX + spacing / 2, centerY + 20, buttonWidth, buttonHeight)
            .build()
        );
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor drawContext, int mouseX, int mouseY, float delta) {
        super.extractRenderState(drawContext, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Render Title
        drawContext.centeredText(
            this.font,
            this.title,
            centerX,
            centerY - 45,
            0xFFFFFFFF
        );

        // Render Prompt Message
        Component messageText = Component.literal("A similar structure was found. Do you want to automatically align the schematic to it?");
        int maxTextWidth = Math.min(this.width - 60, 320);
        List<FormattedCharSequence> wrappedLines = this.font.split(messageText, maxTextWidth);

        int lineHeight = 12;
        int totalTextHeight = wrappedLines.size() * lineHeight;
        int startY = centerY - 10 - (totalTextHeight / 2);

        for (int i = 0; i < wrappedLines.size(); i++) {
            drawContext.centeredText(
                this.font,
                wrappedLines.get(i),
                centerX,
                startY + i * lineHeight,
                0xFFCCCCCC
            );
        }
    }
}
