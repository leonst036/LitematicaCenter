package legaming.tech.litematicacenter.client;

import fi.dy.masa.litematica.schematic.placement.SchematicPlacement;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.text.OrderedText;
import java.util.List;

public class AlignmentConfirmScreen extends Screen {

    private final SchematicPlacement placement;
    private final BlockPos matchedOrigin;
    private final BlockRotation matchedRotation;

    public AlignmentConfirmScreen(SchematicPlacement placement, BlockPos matchedOrigin, BlockRotation matchedRotation) {
        super(Text.literal("Automatic Alignment"));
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
        this.addDrawableChild(
            ButtonWidget.builder(Text.literal("Yes"), (button) -> {
                // Apply the alignment
                LitematicaHelper.INSTANCE.alignPlacement(this.placement, this.matchedOrigin, this.matchedRotation);
                if (this.client != null && this.client.player != null) {
                    this.client.player.sendMessage(
                        Text.literal("[LitematicaCenter] Schematic aligned successfully!")
                            .formatted(Formatting.GREEN),
                        false
                    );
                }
                this.close();
            })
            .dimensions(centerX - buttonWidth - spacing / 2, centerY + 20, buttonWidth, buttonHeight)
            .build()
        );

        // Add "No" button
        this.addDrawableChild(
            ButtonWidget.builder(Text.literal("No"), (button) -> {
                if (this.client != null && this.client.player != null) {
                    this.client.player.sendMessage(
                        Text.literal("[LitematicaCenter] Alignment canceled.")
                            .formatted(Formatting.RED),
                        false
                    );
                }
                this.close();
            })
            .dimensions(centerX + spacing / 2, centerY + 20, buttonWidth, buttonHeight)
            .build()
        );
    }

    @Override
    public void render(DrawContext drawContext, int mouseX, int mouseY, float delta) {
        super.render(drawContext, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int centerY = this.height / 2;

        // Render Title
        drawContext.drawCenteredTextWithShadow(
            this.textRenderer,
            this.title,
            centerX,
            centerY - 45,
            0xFFFFFF
        );

        // Render Prompt Message
        Text messageText = Text.literal("A similar structure was found. Do you want to automatically align the schematic to it?");
        int maxTextWidth = Math.min(this.width - 60, 320);
        List<OrderedText> wrappedLines = this.textRenderer.wrapLines(messageText, maxTextWidth);

        int lineHeight = 12;
        int totalTextHeight = wrappedLines.size() * lineHeight;
        int startY = centerY - 10 - (totalTextHeight / 2);

        for (int i = 0; i < wrappedLines.size(); i++) {
            drawContext.drawCenteredTextWithShadow(
                this.textRenderer,
                wrappedLines.get(i),
                centerX,
                startY + i * lineHeight,
                0xCCCCCC
            );
        }
    }
}
