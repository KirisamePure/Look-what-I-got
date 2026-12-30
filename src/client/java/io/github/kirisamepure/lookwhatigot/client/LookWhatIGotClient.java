package io.github.kirisamepure.lookwhatigot.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.kirisamepure.lookwhatigot.LookWhatIGot;
import io.github.kirisamepure.lookwhatigot.ShareCreativeStackPayload;
import io.github.kirisamepure.lookwhatigot.ShareSlotPayload;
import io.github.kirisamepure.lookwhatigot.client.mixin.AbstractContainerScreenAccessor;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;

public class LookWhatIGotClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(LookWhatIGot.id("main"));
	/** Only used inside container screens together with Ctrl, so it does not clash with vanilla's L (advancements). */
	private static final KeyMapping SHARE_KEY = KeyBindingHelper.registerKeyBinding(
			new KeyMapping("key.look_what_i_got.share", InputConstants.KEY_L, CATEGORY));

	/** Holding the key produces repeated press events; only the first one shares the item. */
	private static boolean shareKeyHeld;

	@Override
	public void onInitializeClient() {
		ClientReceiveMessageEvents.MODIFY_GAME.register((message, overlay) -> SharedItemNames.applyTooltipName(message));
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> containerScreen) {
				shareKeyHeld = false;
				ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> !onKeyPress(client, containerScreen, event));
				ScreenKeyboardEvents.afterKeyRelease(screen).register((s, event) -> {
					if (SHARE_KEY.matches(event)) {
						shareKeyHeld = false;
					}
				});
			}
		});
	}

	/** @return whether the key press was used to share an item */
	private static boolean onKeyPress(Minecraft client, AbstractContainerScreen<?> screen, KeyEvent event) {
		if (!SHARE_KEY.matches(event) || !event.hasControlDown()) {
			return false;
		}

		Slot slot = ((AbstractContainerScreenAccessor) screen).lookWhatIGot$getHoveredSlot();

		if (slot == null || !slot.hasItem()) {
			return false;
		}

		if (!shareKeyHeld) {
			shareKeyHeld = true;
			share(client, screen, slot);
		}

		return true;
	}

	private static void share(Minecraft client, AbstractContainerScreen<?> screen, Slot slot) {
		if (!ClientPlayNetworking.canSend(ShareSlotPayload.TYPE)) {
			client.gui.getChat().addMessage(
					Component.translatable("look_what_i_got.message.not_on_server").withStyle(ChatFormatting.RED));
		} else if (screen instanceof CreativeModeInventoryScreen) {
			ClientPlayNetworking.send(new ShareCreativeStackPayload(slot.getItem().copy()));
		} else {
			ClientPlayNetworking.send(new ShareSlotPayload(screen.getMenu().containerId, slot.index));
		}
	}
}
