package com.cyberday1.starforge.neoforge;

import com.cyberday1.starforge.Starforge;
import com.cyberday1.starforge.client.TableRenderer;
import com.cyberday1.starforge.client.TableScreen;
import com.cyberday1.starforge.common.StarSetting;
import com.cyberday1.starforge.common.TableSelection;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
//? if >=26.4 {
/*import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
*///?} else {
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
//?}

/** Never loaded on a dedicated server. */
@Mod(value = Starforge.MOD_ID, dist = Dist.CLIENT)
public final class StarforgeNeoForgeClient {
    public StarforgeNeoForgeClient(IEventBus modBus) {
        StarSetting.load(FMLPaths.CONFIGDIR.get());
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> TableSelection.tagsUpdated());
        // Screens and renderers are client registries at 26.4.
        //? if >=26.4 {
        /*var screens = DependentDeferredRegister.createMenuScreens(Starforge.MOD_ID);
        screens.registerScreen(StarforgeNeoForge.MENU, TableScreen::new);
        screens.register(modBus);
        var renderers = DependentDeferredRegister.createBlockEntityRenderers(Starforge.MOD_ID);
        renderers.registerRenderer(StarforgeNeoForge.BLOCK_ENTITY, TableRenderer::new);
        renderers.register(modBus);
        *///?} else {
        modBus.addListener((RegisterMenuScreensEvent e) -> e.register(StarforgeNeoForge.MENU.get(), TableScreen::new));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
            e.registerBlockEntityRenderer(StarforgeNeoForge.BLOCK_ENTITY.get(), TableRenderer::new));
        //?}
    }
}
