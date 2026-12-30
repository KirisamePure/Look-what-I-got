package io.github.kirisamepure.lookwhatigot.client;

import java.util.ArrayList;
import java.util.List;

import io.github.kirisamepure.lookwhatigot.client.mixin.GuiGraphicsAccessor;
import org.joml.Vector2ic;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Draws the tooltip an item has in the inventory, with the item's icon in a second box to its right. */
public final class ItemHoverRenderer {
	private static final int ICON_SCALE = 2;
	private static final int ICON_SIZE = 16 * ICON_SCALE;
	/** Distance between the contents of both boxes; each box's border takes up 4 pixels of it. */
	private static final int GAP = 9;
	private static final int SCREEN_MARGIN = 4;

	private ItemHoverRenderer() {
	}

	/** Like {@link GuiGraphics#setTooltipForNextFrame(Font, ItemStack, int, int)}, plus the icon. */
	public static void setTooltipForNextFrame(GuiGraphics graphics, Font font, ItemStack stack, int mouseX, int mouseY) {
		List<ClientTooltipComponent> lines = createLines(font, stack, graphics.guiWidth() - 2 * SCREEN_MARGIN - GAP - ICON_SIZE);

		if (!lines.isEmpty()) {
			((GuiGraphicsAccessor) graphics).lookWhatIGot$setDeferredTooltip(() -> render(graphics, font, stack, lines, mouseX, mouseY));
		}
	}

	private static List<ClientTooltipComponent> createLines(Font font, ItemStack stack, int maxWidth) {
		List<ClientTooltipComponent> lines = new ArrayList<>();

		for (Component line : Screen.getTooltipFromItem(Minecraft.getInstance(), stack)) {
			if (font.width(line) <= maxWidth) {
				lines.add(ClientTooltipComponent.create(line.getVisualOrderText()));
			} else {
				// Vanilla lets long lines run off the screen, which would take the icon with them.
				font.split(line, maxWidth).forEach(part -> lines.add(ClientTooltipComponent.create(part)));
			}
		}

		stack.getTooltipImage().ifPresent(image -> lines.add(lines.isEmpty() ? 0 : 1, ClientTooltipComponent.create(image)));
		return lines;
	}

	private static void render(GuiGraphics graphics, Font font, ItemStack stack, List<ClientTooltipComponent> lines, int mouseX, int mouseY) {
		ResourceLocation style = stack.get(DataComponents.TOOLTIP_STYLE);
		IconPositioner positioner = new IconPositioner();
		graphics.renderTooltip(font, lines, mouseX, mouseY, positioner, style);

		TooltipRenderUtil.renderTooltipBackground(graphics, positioner.iconX, positioner.iconY, ICON_SIZE, ICON_SIZE, style);
		graphics.pose().pushMatrix();
		graphics.pose().translate(positioner.iconX, positioner.iconY);
		graphics.pose().scale(ICON_SCALE, ICON_SCALE);
		graphics.renderItem(stack, 0, 0);
		graphics.renderItemDecorations(font, stack, 0, 0);
		graphics.pose().popMatrix();
	}

	/** Places the tooltip as vanilla would if it included the icon, and remembers where the icon goes. */
	private static final class IconPositioner implements ClientTooltipPositioner {
		private int iconX;
		private int iconY;

		@Override
		public Vector2ic positionTooltip(int screenWidth, int screenHeight, int mouseX, int mouseY, int width, int height) {
			Vector2ic position = DefaultTooltipPositioner.INSTANCE.positionTooltip(
					screenWidth, screenHeight, mouseX, mouseY, width + GAP + ICON_SIZE, Math.max(height, ICON_SIZE));
			this.iconX = position.x() + width + GAP;
			this.iconY = Math.max(position.y(), SCREEN_MARGIN);
			return position;
		}
	}
}
