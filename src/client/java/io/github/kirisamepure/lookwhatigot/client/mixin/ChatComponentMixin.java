package io.github.kirisamepure.lookwhatigot.client.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.kirisamepure.lookwhatigot.client.SharedItemNames;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.util.FormattedCharSequence;

@Mixin(ChatComponent.class)
abstract class ChatComponentMixin {
	@ModifyExpressionValue(method = "addMessageToDisplayQueue", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/components/ComponentRenderUtils;wrapComponents(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/client/gui/Font;)Ljava/util/List;"))
	private List<FormattedCharSequence> lookWhatIGot$animateItemNames(List<FormattedCharSequence> lines) {
		return SharedItemNames.animate(lines);
	}
}
