package io.github.kirisamepure.lookwhatigot;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.ResourceLocation;

public class LookWhatIGot implements ModInitializer {
	public static final String MOD_ID = "look_what_i_got";

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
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
