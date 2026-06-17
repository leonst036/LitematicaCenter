package legaming.tech.litematicacenter.client

import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.gui.components.Button
import net.minecraft.client.gui.components.AbstractSliderButton
import net.minecraft.network.chat.Component

class ModConfigScreen(private val parent: Screen) : Screen(Component.literal("LitematicaCenter Config")) {

    private lateinit var slider: SimilaritySlider

    override fun init() {
        super.init()

        val centerX = width / 2
        val centerY = height / 2

        slider = SimilaritySlider(
            centerX - 100,
            centerY - 10,
            200,
            20,
            LitematicaCenterConfig.data.similarityThreshold
        ) { newValue ->
            LitematicaCenterConfig.data.similarityThreshold = newValue
        }
        addRenderableWidget(slider)

        // Reset to Default button
        addRenderableWidget(
            Button.builder(Component.literal("Reset to Default")) { _ ->
                slider.setSliderValue(0.8)
                LitematicaCenterConfig.data.similarityThreshold = 0.8
            }
                .bounds(centerX - 100, centerY + 20, 200, 20)
                .build()
        )

        // Save and Back button
        addRenderableWidget(
            Button.builder(Component.literal("Save and Back")) { _ ->
                LitematicaCenterConfig.save()
                minecraft?.setScreen(parent)
            }
                .bounds(centerX - 100, centerY + 50, 200, 20)
                .build()
        )
    }

    override fun extractRenderState(drawContext: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        extractBackground(drawContext, mouseX, mouseY, delta)
        super.extractRenderState(drawContext, mouseX, mouseY, delta)

        // Draw the title
        drawContext.centeredText(
            font,
            title,
            width / 2,
            height / 2 - 50,
            0xFFFFFFFF.toInt()
        )
        
        // Draw description text for user
        drawContext.centeredText(
            font,
            Component.literal("Configure the minimum percentage of blocks matching"),
            width / 2,
            height / 2 - 80,
            0xFFAAAAAA.toInt()
        )
        drawContext.centeredText(
            font,
            Component.literal("to prompt schematic alignment."),
            width / 2,
            height / 2 - 68,
            0xFFAAAAAA.toInt()
        )
    }

    override fun onClose() {
        LitematicaCenterConfig.save()
        minecraft?.setScreen(parent)
    }

    class SimilaritySlider(
        x: Int, y: Int, width: Int, height: Int,
        initialValue: Double,
        private val onChange: (Double) -> Unit
    ) : AbstractSliderButton(
        x, y, width, height,
        Component.literal("Matching Threshold: ${(initialValue * 100).toInt()}%"),
        initialValue
    ) {
        override fun updateMessage() {
            setMessage(Component.literal("Matching Threshold: ${(value * 100).toInt()}%"))
        }

        override fun applyValue() {
            onChange(value)
        }

        fun setSliderValue(newValue: Double) {
            this.value = newValue
            updateMessage()
        }
    }
}
