package io.github.kirisamepure.lookwhatigot;

import java.util.Map;
import java.util.WeakHashMap;

import io.netty.buffer.Unpooled;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

final class ItemSharing {
	/** Every online player receives the whole item, so refuse e.g. shulker boxes stuffed with full books. */
	static final int MAX_MESSAGE_BYTES = 256 * 1024;
	private static final int COOLDOWN_TICKS = 20;

	private static final Logger LOGGER = LoggerFactory.getLogger(LookWhatIGot.MOD_ID);
	private static final Map<ServerPlayer, Integer> LAST_SHARE_TICK = new WeakHashMap<>();

	private ItemSharing() {
	}

	static void shareSlot(ServerPlayer player, ShareSlotPayload payload) {
		AbstractContainerMenu menu = player.containerMenu;

		if (menu.containerId == payload.containerId() && payload.slot() >= 0 && payload.slot() < menu.slots.size()) {
			share(player, menu.getSlot(payload.slot()).getItem());
		}
	}

	static void shareCreativeStack(ServerPlayer player, ShareCreativeStackPayload payload) {
		if (player.hasInfiniteMaterials()) {
			share(player, payload.stack());
		}
	}

	private static void share(ServerPlayer player, ItemStack stack) {
		MinecraftServer server = player.level().getServer();
		int now = server.getTickCount();
		Integer last = LAST_SHARE_TICK.get(player);

		if (stack.isEmpty() || last != null && now - last < COOLDOWN_TICKS) {
			return;
		}

		LAST_SHARE_TICK.put(player, now);

		// getDisplayName() attaches the complete stack as a hover event, so clients without the mod
		// still get the vanilla tooltip.
		Component message = Component.translatable("chat.type.text", player.getDisplayName(), stack.getDisplayName());

		if (canSend(message, server)) {
			server.getPlayerList().broadcastSystemMessage(message, false);
		} else {
			player.sendSystemMessage(Component.translatable("look_what_i_got.message.too_large").withStyle(ChatFormatting.RED));
		}
	}

	private static boolean canSend(Component message, MinecraftServer server) {
		RegistryFriendlyByteBuf buf = new RegistryFriendlyByteBuf(Unpooled.buffer(), server.registryAccess());

		try {
			ComponentSerialization.TRUSTED_STREAM_CODEC.encode(buf, message);
			return buf.readableBytes() <= MAX_MESSAGE_BYTES;
		} catch (RuntimeException e) {
			// An unencodable message would disconnect everyone it is sent to.
			LOGGER.warn("Could not encode shared item", e);
			return false;
		} finally {
			buf.release();
		}
	}
}
