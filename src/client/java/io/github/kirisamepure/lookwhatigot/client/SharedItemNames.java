package io.github.kirisamepure.lookwhatigot.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.common.collect.MapMaker;
import io.github.kirisamepure.lookwhatigot.LookWhatIGot;
import org.jetbrains.annotations.Nullable;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;
import net.minecraft.world.item.ItemStack;

/**
 * Makes the names of shared items in chat look like they do in the tooltip. Mods often color names only on
 * the client, so the name in the server's message can lack those colors, and they can change over time.
 */
public final class SharedItemNames {
	/**
	 * Names by the hover event of the message they appear in. The event instance survives line wrapping and
	 * other mods rebuilding the message, so it identifies the name's characters. Weak keys compare by identity.
	 */
	private static final Map<HoverEvent, LiveName> LIVE_NAMES = new MapMaker().weakKeys().makeMap();

	private SharedItemNames() {
	}

	static Component applyTooltipName(Component message) {
		if (message.getContents() instanceof TranslatableContents contents
				&& contents.getKey().equals(LookWhatIGot.SHARED_MESSAGE_KEY)
				&& contents.getArgs().length == 2
				&& contents.getArgs()[1] instanceof Component item
				&& item.getStyle().getHoverEvent() instanceof HoverEvent.ShowItem event) {
			Component name = getTooltipName(event.item());

			if (name != null) {
				LIVE_NAMES.put(event, new LiveName(event.item()));
				Component newItem = ComponentUtils.wrapInSquareBrackets(name).withStyle(item.getStyle());
				return LookWhatIGot.sharedMessage((Component) contents.getArgs()[0], newItem).withStyle(message.getStyle());
			}
		}

		return message;
	}

	@Nullable
	private static Component getTooltipName(ItemStack stack) {
		List<Component> tooltip = Screen.getTooltipFromItem(Minecraft.getInstance(), stack);

		// Tooltips can be hidden, and mods can put other lines above the name.
		return !tooltip.isEmpty() && tooltip.getFirst().getString().contains(stack.getHoverName().getString())
				? tooltip.getFirst() : null;
	}

	/** Wraps the lines of a chat message so that shared item names in it are restyled whenever they are drawn. */
	public static List<FormattedCharSequence> animate(List<FormattedCharSequence> lines) {
		List<FormattedCharSequence> result = new ArrayList<>(lines.size());
		HoverEvent[] event = new HoverEvent[1];
		int position = 0;

		for (FormattedCharSequence line : lines) {
			event[0] = null;
			line.accept((index, style, codePoint) -> {
				if (style.getHoverEvent() != null && LIVE_NAMES.containsKey(style.getHoverEvent())) {
					event[0] = style.getHoverEvent();
					return false;
				}

				return true;
			});
			LiveName name = event[0] == null ? null : LIVE_NAMES.get(event[0]);

			if (name == null) {
				result.add(line);
			} else {
				// A long name continues on the next line, so its characters are matched from there on.
				LiveLine liveLine = new LiveLine(line, event[0], name, position);
				position = liveLine.findEnd();
				result.add(liveLine);
			}
		}

		return result;
	}

	private record StyledChar(int codePoint, Style style) {
	}

	private static final class LiveName {
		/** Refresh at most once per frame at 60 FPS, since building a tooltip is not free. */
		private static final long REFRESH_MILLIS = 16;

		private final ItemStack stack;
		private List<StyledChar> chars = List.of();
		private long lastRefresh = Long.MIN_VALUE;

		private LiveName(ItemStack stack) {
			this.stack = stack;
		}

		private List<StyledChar> getChars() {
			long now = Util.getMillis();

			if (this.lastRefresh == Long.MIN_VALUE || now - this.lastRefresh >= REFRESH_MILLIS) {
				this.lastRefresh = now;
				Component name = getTooltipName(this.stack);

				if (name != null) {
					List<StyledChar> newChars = new ArrayList<>();
					name.getVisualOrderText().accept((index, style, codePoint) -> newChars.add(new StyledChar(codePoint, style)));
					this.chars = newChars;
				}
			}

			return this.chars;
		}
	}

	private record LiveLine(FormattedCharSequence line, HoverEvent event, LiveName name, int start) implements FormattedCharSequence {
		@Override
		public boolean accept(FormattedCharSink sink) {
			List<StyledChar> chars = this.name.getChars();
			int[] position = {this.start};

			return this.line.accept((index, style, codePoint) -> {
				int match = this.match(chars, position, style, codePoint);
				return sink.accept(index, match < 0 ? style : chars.get(match).style().applyTo(style), codePoint);
			});
		}

		private int findEnd() {
			List<StyledChar> chars = this.name.getChars();
			int[] position = {this.start};
			this.line.accept((index, style, codePoint) -> {
				this.match(chars, position, style, codePoint);
				return true;
			});
			return position[0];
		}

		/**
		 * Finds the character of the live name that a character of the message shows. The message also contains
		 * brackets, which have no match, and lacks spaces dropped by line wrapping, which are skipped.
		 */
		private int match(List<StyledChar> chars, int[] position, Style style, int codePoint) {
			if (style.getHoverEvent() == this.event) {
				for (int i = position[0]; i < chars.size(); i++) {
					if (chars.get(i).codePoint() == codePoint) {
						position[0] = i + 1;
						return i;
					}
				}
			}

			return -1;
		}
	}
}
