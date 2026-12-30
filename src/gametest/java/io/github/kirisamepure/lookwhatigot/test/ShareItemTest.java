package io.github.kirisamepure.lookwhatigot.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.kirisamepure.lookwhatigot.ShareCreativeStackPayload;
import io.github.kirisamepure.lookwhatigot.ShareSlotPayload;
import io.github.kirisamepure.lookwhatigot.client.mixin.AbstractContainerScreenAccessor;
import io.github.kirisamepure.lookwhatigot.test.mixin.ChatComponentAccessor;
import io.netty.buffer.Unpooled;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.mixin.client.gametest.input.KeyboardAccessor;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.InputQuirks;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class ShareItemTest implements FabricClientGameTest {
	private static final String SWORD = "diamond_sword[custom_name={text:\"Test Blade\"},damage=400,"
			+ "enchantments={sharpness:5,looting:3,unbreaking:3},lore=[\"First lore line\",{text:\"Second lore line\",color:\"gold\"}]]";
	private static final String LONG_LORE = "oak_log[lore=[\"" + "a very long line ".repeat(12) + "\"]] 5";

	/** Item in the last chat message, or null if there was none since the last share. */
	private final AtomicReference<ItemStack> received = new AtomicReference<>();
	private int messages;
	private float rainbowPhase;

	@Override
	public void runTest(ClientGameTestContext context) {
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			ItemStack stack = findItem(message);

			// Commands such as /give also print items; only look at "player showed [item]".
			if (stack != null && message.getString().matches("\\w+ showed \\[.*]")) {
				received.set(stack);
				messages++;
			}
		});

		// Like mods that color names only while building the tooltip on the client.
		ItemTooltipCallback.EVENT.register((stack, tooltipContext, type, lines) -> {
			if (stack.is(Items.BLAZE_ROD)) {
				MutableComponent name = Component.empty();
				String text = stack.getHoverName().getString();

				for (int i = 0; i < text.length(); i++) {
					name.append(Component.literal(text.substring(i, i + 1)).withColor(Mth.hsvToRgb(Mth.frac((float) i / text.length() + rainbowPhase), 1, 1)));
				}

				lines.set(0, name);
			}
		});

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			world.getClientWorld().waitForChunksRender();
			server.runCommand("gamemode survival @a");
			server.runCommand("item replace entity @a hotbar.0 with " + SWORD);
			server.runCommand("item replace entity @a hotbar.1 with " + LONG_LORE);
			server.runCommand("item replace entity @a hotbar.2 with stone 64");
			server.runCommand("item replace entity @a hotbar.3 with bundle[bundle_contents=[{id:\"minecraft:diamond\",count:5},{id:\"minecraft:apple\"}]]");
			context.waitTicks(10);

			for (int slot = 0; slot < 4; slot++) {
				ItemStack shared = shareFromInventory(context, slot);
				ItemStack expected = held(context, slot);
				check(ItemStack.matches(shared, expected), "expected " + expected + " but got " + shared);
				checkCodecs(context, shared);
				hoverInChat(context, "slot-" + slot);
			}

			server.runCommand("item replace entity @a hotbar.4 with blaze_rod");
			shareFromInventory(context, 4);
			List<TextColor> colors = nameColorsInChat(context);
			check(new HashSet<>(colors).size() >= 8, "tooltip name colors are missing in chat: " + colors);
			rainbowPhase = 0.5F;
			context.waitTicks(3);
			List<TextColor> laterColors = nameColorsInChat(context);
			check(laterColors.size() == colors.size(), "name length changed");

			for (int k = 0; k < colors.size(); k++) {
				check(!laterColors.get(k).equals(colors.get(k)), "name color " + k + " does not animate");
			}

			// Wrapped onto several lines, every character must still get its own color.
			context.runOnClient(client -> client.options.chatWidth().set(0.0));
			server.runCommand("item replace entity @a hotbar.4 with blaze_rod[item_name=\"abcdefgh ijklmnop qrstuvwx yz012345 67890\"]");
			shareFromInventory(context, 4);
			int wrappedColors = new HashSet<>(nameColorsInChat(context)).size();
			check(wrappedColors == 37, "expected 37 colors in the wrapped name but got " + wrappedColors);
			hoverInChat(context, "rainbow-wrapped");
			context.runOnClient(client -> client.options.chatWidth().set(1.0));
			hoverInChat(context, "rainbow");

			server.runCommand("gamemode creative @a");
			context.waitTicks(30);
			context.getInput().pressKey(options -> options.keyInventory);
			context.waitForScreen(CreativeModeInventoryScreen.class);
			ItemStack expected = hover(context, 0);
			check(ItemStack.matches(share(context), expected), "creative item was not shared");
			context.setScreen(() -> null);
			hoverInChat(context, "creative");
		}
	}

	private ItemStack shareFromInventory(ClientGameTestContext context, int hotbarSlot) {
		context.waitTicks(25);
		context.getInput().pressKey(options -> options.keyInventory);
		context.waitForScreen(InventoryScreen.class);
		hover(context, 36 + hotbarSlot);

		int before = messages;
		context.getInput().pressKey(InputConstants.KEY_L);
		context.waitTicks(5);
		check(messages == before, "shared without Ctrl");

		ItemStack stack = share(context);
		context.setScreen(() -> null);
		return stack;
	}

	private ItemStack share(ClientGameTestContext context) {
		received.set(null);
		int before = messages;
		// TestInput never sets the modifier flags that real key events carry, so send the events directly.
		context.runOnClient(client -> sendCtrlL(client, InputConstants.PRESS));

		for (int i = 0; i < 30; i++) {
			context.runOnClient(client -> sendCtrlL(client, InputConstants.REPEAT));
			context.waitTick();
		}

		context.runOnClient(client -> sendCtrlL(client, InputConstants.RELEASE));
		context.waitFor(client -> received.get() != null);
		check(messages == before + 1, "shared more than once");
		return received.get();
	}

	private static void sendCtrlL(Minecraft client, int action) {
		((KeyboardAccessor) client.keyboardHandler).invokeOnKey(client.getWindow().handle(), action,
				new KeyEvent(InputConstants.KEY_L, 0, InputQuirks.EDIT_SHORTCUT_KEY_MODIFIER));
	}

	/** Moves the mouse over a menu slot and returns its item. */
	private static ItemStack hover(ClientGameTestContext context, int index) {
		double[] pos = context.computeOnClient(client -> {
			AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) client.screen;
			var slot = screen.getMenu().getSlot(index);
			int left = (screen.width - (screen instanceof CreativeModeInventoryScreen ? 195 : 176)) / 2;
			int top = (screen.height - (screen instanceof CreativeModeInventoryScreen ? 136 : 166)) / 2;
			return toWindow(client, left + slot.x + 8, top + slot.y + 8);
		});
		context.getInput().setCursorPos(pos[0], pos[1]);
		context.waitTicks(2);
		return context.computeOnClient(client -> {
			var slot = ((AbstractContainerScreenAccessor) client.screen).lookWhatIGot$getHoveredSlot();
			check(slot != null && slot.index == index, "slot " + index + " is not hovered");
			return slot.getItem().copy();
		});
	}

	/** The integrated server passes packets by reference, so check separately that they survive the network. */
	private static void checkCodecs(ClientGameTestContext context, ItemStack stack) {
		context.runOnClient(client -> {
			var buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), client.level.registryAccess());
			ShareCreativeStackPayload.CODEC.encode(buf, new ShareCreativeStackPayload(stack));
			check(ItemStack.matches(stack, ShareCreativeStackPayload.CODEC.decode(buf).stack()), "creative payload changed the item");

			ShareSlotPayload slot = new ShareSlotPayload(3, 200);
			ShareSlotPayload.CODEC.encode(buf, slot);
			check(slot.equals(ShareSlotPayload.CODEC.decode(buf)), "slot payload changed");

			ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, stack.getDisplayName());
			check(ItemStack.matches(stack, findItem(ComponentSerialization.TRUSTED_STREAM_CODEC.decode(buf))), "chat message changed the item");
			check(!buf.isReadable(), "unread data left");
			buf.release();
		});
	}

	/** Colors of the characters of the newest item name as the chat currently draws them, without brackets. */
	private static List<TextColor> nameColorsInChat(ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			List<GuiMessage.Line> lines = ((ChatComponentAccessor) client.gui.getChat()).getTrimmedMessages();
			List<TextColor> colors = new ArrayList<>();
			int end = 1;

			while (end < lines.size() && !lines.get(end).endOfEntry()) {
				end++;
			}

			for (int i = end - 1; i >= 0; i--) {
				lines.get(i).content().accept((index, style, codePoint) -> {
					if (style.getHoverEvent() instanceof HoverEvent.ShowItem && Character.isLetterOrDigit(codePoint)) {
						colors.add(style.getColor());
					}

					return true;
				});
			}

			return colors;
		});
	}

	private static ItemStack held(ClientGameTestContext context, int slot) {
		return context.computeOnClient(client -> client.player.getInventory().getItem(slot).copy());
	}

	/** Opens the chat and moves the mouse over the item in the newest message. */
	private static void hoverInChat(ClientGameTestContext context, String screenshot) {
		context.setScreen(() -> new ChatScreen("", false));
		context.waitTicks(2);
		double[] pos = context.computeOnClient(client -> {
			for (int y = client.getWindow().getGuiScaledHeight() - 15; y > 0; y--) {
				for (int x = 0; x < client.getWindow().getGuiScaledWidth(); x++) {
					Style style = client.gui.getChat().getClickedComponentStyleAt(x, y);

					if (style != null && style.getHoverEvent() instanceof HoverEvent.ShowItem) {
						return toWindow(client, x + 5, y - 3);
					}
				}
			}

			throw new AssertionError("no item in chat");
		});
		context.getInput().setCursorPos(pos[0], pos[1]);
		context.waitTicks(3);
		context.takeScreenshot(screenshot);
		context.setScreen(() -> null);
	}

	private static double[] toWindow(Minecraft client, double x, double y) {
		var window = client.getWindow();
		return new double[] {
			x * window.getScreenWidth() / window.getGuiScaledWidth(),
			y * window.getScreenHeight() / window.getGuiScaledHeight()
		};
	}

	private static ItemStack findItem(Component message) {
		return message.visit((style, text) -> style.getHoverEvent() instanceof HoverEvent.ShowItem(ItemStack stack)
				? Optional.of(stack) : Optional.empty(), Style.EMPTY).orElse(null);
	}

	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
