package com.bridge.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Auto Bridge+ for Minecraft Java 26.3: V turns it on and off, then the held block is placed under the player. */
public final class BridgeModClient implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("bridge-mod");

    /** After falling further than this, a block is placed without checking the space first. */
    private static final double RESCUE_FALL_DISTANCE = 2.5;

    /** Shown above the hotbar while the mod is on. The game fades it out after 3 seconds, so it is sent again every second. */
    private static final Component ON_TEXT = Component.literal("Auto Bridge: ON").withStyle(ChatFormatting.GREEN);
    private static final int TEXT_INTERVAL_TICKS = 20;

    private static KeyMapping toggleKey;
    private static boolean active;
    private static int ticksUntilText;

    @Override
    public void onInitializeClient() {
        toggleKey = new KeyMapping(
            "key.bridge-mod.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_V, KeyMapping.Category.GAMEPLAY
        );
        LOGGER.info("[Bridge Mod] initialized, press V to start");
    }

    /** Called by MinecraftMixin at the end of every client tick. */
    public static void onClientTick(Minecraft client) {
        LocalPlayer player = client.player;
        if (player == null || client.level == null) {
            return;
        }

        while (toggleKey.consumeClick()) {
            active = !active;
            ticksUntilText = 0;
            if (!active) {
                client.gui.hud.setOverlayMessage(Component.empty(), false);
            }
        }

        if (active) {
            showText(client);
            bridge(client, player);
        }
    }

    private static void showText(Minecraft client) {
        if (ticksUntilText-- <= 0) {
            client.gui.hud.setOverlayMessage(ON_TEXT, false);
            ticksUntilText = TEXT_INTERVAL_TICKS - 1;
        }
    }

    private static void bridge(Minecraft client, LocalPlayer player) {
        ItemStack held = player.getMainHandItem();
        boolean holdsBlock = held.getItem() instanceof BlockItem;

        // Sneak on the last block, or with an empty hand, so the player slows down before running out.
        setSneaking(player, (holdsBlock || held.isEmpty()) && held.getCount() <= 1);

        if (!holdsBlock) {
            return;
        }

        BlockPos below = player.blockPosition().below();
        if (player.fallDistance > RESCUE_FALL_DISTANCE || canPlaceAt(client, player, below)) {
            place(client, player, below);
        }
    }

    private static boolean canPlaceAt(Minecraft client, LocalPlayer player, BlockPos pos) {
        BlockState state = client.level.getBlockState(pos);
        if (!state.isAir() && state.getFluidState().isEmpty()) {
            return false;
        }

        // The new block must not end up inside the player.
        boolean insidePlayer = player.getBoundingBox().minY < pos.getY() + 1.0 && player.getBoundingBox().maxY > pos.getY();
        return !insidePlayer;
    }

    private static void place(Minecraft client, LocalPlayer player, BlockPos pos) {
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit);
    }

    private static void setSneaking(LocalPlayer player, boolean sneak) {
        Input keys = player.input.keyPresses;
        player.input.keyPresses = new Input(
            keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), sneak, keys.sprint()
        );
    }
}
