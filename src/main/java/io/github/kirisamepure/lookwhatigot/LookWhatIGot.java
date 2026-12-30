package io.github.kirisamepure.lookwhatigot;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;

public class LookWhatIGot implements ModInitializer {
	public static final String MOD_ID = "look_what_i_got";
	public static final String SHARED_MESSAGE_KEY = "look_what_i_got.message.shared";

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	/** The fallback is what players without the mod see. */
	public static MutableComponent sharedMessage(Component playerName, Component item) {
		return Component.translatableWithFallback(SHARED_MESSAGE_KEY, "%s 展示了 %s", playerName, item);
	}

	@Override
	public void onInitialize() {
		PayloadTypeRegistry.playC2S().register(ShareSlotPayload.TYPE, ShareSlotPayload.CODEC);
		// Creative stacks carry their data with them, which can exceed the vanilla 32 KiB payload limit.
		PayloadTypeRegistry.playC2S().registerLarge(ShareCreativeStackPayload.TYPE, ShareCreativeStackPayload.CODEC, ItemSharing.MAX_MESSAGE_BYTES);

		ServerPlayNetworking.registerGlobalReceiver(ShareSlotPayload.TYPE,
				(payload, context) -> ItemSharing.shareSlot(context.player(), payload));
		ServerPlayNetworking.registerGlobalReceiver(ShareCreativeStackPayload.TYPE,
				(payload, context) -> ItemSharing.shareCreativeStack(context.player(), payload));
	}
}
