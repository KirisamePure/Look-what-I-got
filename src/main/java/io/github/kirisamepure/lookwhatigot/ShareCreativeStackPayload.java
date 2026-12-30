package io.github.kirisamepure.lookwhatigot;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;

/**
 * Asks the server to show an item from the creative inventory, whose slots only exist on the client.
 * The server only accepts it from players who could create the item anyway.
 */
public record ShareCreativeStackPayload(ItemStack stack) implements CustomPacketPayload {
	public static final Type<ShareCreativeStackPayload> TYPE = new Type<>(LookWhatIGot.id("share_creative_stack"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ShareCreativeStackPayload> CODEC = StreamCodec.composite(
			ItemStack.validatedStreamCodec(ItemStack.OPTIONAL_UNTRUSTED_STREAM_CODEC), ShareCreativeStackPayload::stack,
			ShareCreativeStackPayload::new);

	@Override
	public Type<ShareCreativeStackPayload> type() {
		return TYPE;
	}
}
