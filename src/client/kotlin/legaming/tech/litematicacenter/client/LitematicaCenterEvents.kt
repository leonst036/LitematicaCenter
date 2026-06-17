package legaming.tech.litematicacenter.client

import fi.dy.masa.litematica.schematic.placement.SchematicPlacement
import net.fabricmc.api.EnvType
import net.fabricmc.loader.api.FabricLoader

object LitematicaCenterEvents {

    /**
     * Fired when a Litematica schematic placement is loaded and added to the active placements.
     */
    fun onSchematicPlacementAdded(placement: SchematicPlacement) {
        if (FabricLoader.getInstance().environmentType == EnvType.CLIENT) {
            LitematicaCenterClientLogic.run(placement)
        }
    }
}
