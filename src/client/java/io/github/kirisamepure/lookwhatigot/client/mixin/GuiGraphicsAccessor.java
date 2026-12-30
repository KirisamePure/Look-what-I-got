package io.github.kirisamepure.lookwhatigot.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import net.minecraft.client.gui.GuiGraphics;

@Mixin(GuiGraphics.class)
public interface GuiGraphicsAccessor {
	@Accessor("deferredTooltip")
	void lookWhatIGot$setDeferredTooltip(Runnable tooltip);
}
