package io.github.kirisamepure.lookwhatigot;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Asks the server to show the item in a slot of the currently open menu. Only the slot is sent, so the
 * server decides what the item is and a modified client cannot show an item it does not have.
 */
public record ShareSlotPayload(int containerId, int slot) implements CustomPacketPayload {
	public static final Type<ShareSlotPayload> TYPE = new Type<>(LookWhatIGot.id("share_slot"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ShareSlotPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.CONTAINER_ID, ShareSlotPayload::containerId,
			ByteBufCodecs.VAR_INT, ShareSlotPayload::slot,
			ShareSlotPayload::new);

	@Override
	public Type<ShareSlotPayload> type() {
		return TYPE;
	}
}
