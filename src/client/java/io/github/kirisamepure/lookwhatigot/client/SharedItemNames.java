package io.github.kirisamepure.lookwhatigot.client;

import java.util.List;

import io.github.kirisamepure.lookwhatigot.LookWhatIGot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.item.ItemStack;

/**
 * Makes item names in chat look like they do in the tooltip. Mods often color names only on the client,
 * so the name in the server's message can lack those colors.
 */
final class SharedItemNames {
	private SharedItemNames() {
	}

	static Component applyTooltipName(Component message) {
		if (message.getContents() instanceof TranslatableContents contents
				&& contents.getKey().equals(LookWhatIGot.SHARED_MESSAGE_KEY)
				&& contents.getArgs().length == 2
				&& contents.getArgs()[1] instanceof Component item
				&& item.getStyle().getHoverEvent() instanceof HoverEvent.ShowItem(ItemStack stack)) {
			List<Component> tooltip = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);

			// Tooltips can be hidden, and mods can put other lines above the name.
			if (!tooltip.isEmpty() && tooltip.getFirst().getString().contains(stack.getHoverName().getString())) {
				Component name = ComponentUtils.wrapInSquareBrackets(tooltip.getFirst()).withStyle(item.getStyle());
				return LookWhatIGot.sharedMessage((Component) contents.getArgs()[0], name).withStyle(message.getStyle());
			}
		}

		return message;
	}
}
