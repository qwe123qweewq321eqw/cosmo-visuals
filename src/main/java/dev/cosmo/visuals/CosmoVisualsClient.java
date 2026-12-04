package dev.cosmo.visuals;

import com.mojang.blaze3d.platform.InputConstants;
import dev.cosmo.visuals.fx.Effects;
import dev.cosmo.visuals.gui.CosmoScreen;
import dev.cosmo.visuals.hud.CosmoHud;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionResult;

public class CosmoVisualsClient implements ClientModInitializer {
    public static final String MOD_ID = "cosmovisuals";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }

    private static KeyMapping openMenuKey;

    @Override
    public void onInitializeClient() {
        Config.load();

        KeyMapping.Category category = KeyMapping.Category.register(id("main"));
        openMenuKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.cosmovisuals.menu",
                InputConstants.Type.KEYSYM,
                InputConstants.KEY_RSHIFT,
                category));

        // Every client tick: effects + menu key
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openMenuKey.consumeClick()) {
                client.gui.setScreen(new CosmoScreen(client.gui.screen()));
            }
            Effects.tick(client);
        });

        // Hit detection (client side only)
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hitResult) -> {
            if (level.isClientSide()) {
                Effects.onAttack(entity);
            }
            return InteractionResult.PASS;
        });

        CosmoHud.register();
    }
}
