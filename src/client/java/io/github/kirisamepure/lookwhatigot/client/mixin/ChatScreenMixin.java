package io.github.kirisamepure.lookwhatigot.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.kirisamepure.lookwhatigot.client.ItemHoverRenderer;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;

@Mixin(ChatScreen.class)
abstract class ChatScreenMixin {
	@WrapOperation(method = "render", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphics;renderComponentHoverEffect(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Style;II)V"))
	private void lookWhatIGot$addItemIcon(GuiGraphics graphics, Font font, @Nullable Style style, int mouseX, int mouseY, Operation<Void> original) {
		original.call(graphics, font, style, mouseX, mouseY);

		if (style != null && style.getHoverEvent() instanceof HoverEvent.ShowItem(var stack)) {
			ItemHoverRenderer.setTooltipForNextFrame(graphics, font, stack, mouseX, mouseY);
		}
	}
}
