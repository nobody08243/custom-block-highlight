package com.customblockhighlight;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import com.customblockhighlight.compat.BlockCompat;

/**
 * Top toolbar · left searchable grid · right selected list (color / delete / ID).
 */
public class BlockPickerScreen extends Screen {
	private static final int CELL = 20;
	private static final int PAD = 8;
	private static final int RIGHT_W = 228;
	private static final int ROW_H = 22;
	private static final int[] PRESETS = {
			0x59F2FF59, 0x80FF5050, 0x8050FF50, 0x805050FF,
			0x80FFFF50, 0x80FF50FF, 0x8050FFFF, 0x80FFFFFF,
			0x80FFA500, 0x80AA00FF
	};

	private final Screen parent;
	private EditBox searchBox;
	private EditBox idInput;
	private List<Block> allBlocks = List.of();
	private List<Block> filtered = List.of();
	private int scrollRow;
	private int gridTop;
	private int gridLeft;
	private int cols;
	private int visibleRows;
	private int selectedPanelX;
	private int listTop;
	private int listScroll;

	public BlockPickerScreen(Screen parent) {
		super(Lang.c("customblockhighlight.gui.picker.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		allBlocks = new ArrayList<>();
		for (Block block : BuiltInRegistries.BLOCK) {
			if (block == Blocks.AIR || block == Blocks.CAVE_AIR || block == Blocks.VOID_AIR) {
				continue;
			}
			allBlocks.add(block);
		}
		allBlocks.sort(Comparator.comparing(b -> BlockCompat.keyOf(b).toString()));
		filtered = new ArrayList<>(allBlocks);

		selectedPanelX = this.width - RIGHT_W - PAD;
		gridLeft = PAD;
		gridTop = 54;
		cols = Math.max(5, (selectedPanelX - gridLeft - 10) / CELL);
		visibleRows = Math.max(3, (this.height - gridTop - 10) / CELL);
		listTop = 76;
		scrollRow = 0;
		listScroll = 0;

		int y1 = 6;
		int y2 = 28;

		addRenderableWidget(Button.builder(
				Configs.Generic.SCAN_WATERLOGGED.getBooleanValue() ? Lang.c("customblockhighlight.gui.picker.waterlogged_on") : Lang.c("customblockhighlight.gui.picker.waterlogged_off"),
				b -> {
					boolean next = !Configs.Generic.SCAN_WATERLOGGED.getBooleanValue();
					Configs.Generic.SCAN_WATERLOGGED.setBooleanValue(next);
					Configs.saveToFile();
					BlockScanner.resetProgress();
					b.setMessage(next ? Lang.c("customblockhighlight.gui.picker.waterlogged_on") : Lang.c("customblockhighlight.gui.picker.waterlogged_off"));
				}).bounds(PAD, y1, 72, 18).build());

		addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.picker.blast_proof"), b -> addAllBlastProof())
				.bounds(PAD + 76, y1, 64, 18).build());

		addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.picker.clear"), b -> {
			Targets.clear();
			Configs.saveToFile();
			BlockScanner.resetProgress();
		}).bounds(PAD + 144, y1, 64, 18).build());

		addRenderableWidget(Button.builder(
				Configs.Generic.SHOW_HUD.getBooleanValue() ? Lang.c("customblockhighlight.gui.picker.hud_on") : Lang.c("customblockhighlight.gui.picker.hud_off"),
				b -> {
					boolean next = !Configs.Generic.SHOW_HUD.getBooleanValue();
					Configs.Generic.SHOW_HUD.setBooleanValue(next);
					Configs.saveToFile();
					b.setMessage(next ? Lang.c("customblockhighlight.gui.picker.hud_on") : Lang.c("customblockhighlight.gui.picker.hud_off"));
				}).bounds(PAD + 212, y1, 56, 18).build());

		addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.picker.done"), b -> onClose())
				.bounds(this.width - PAD - 52, y1, 52, 18).build());

		int searchW = Math.min(220, selectedPanelX - gridLeft - 8);
		searchBox = new EditBox(this.font, gridLeft, y2, searchW, 18, Lang.c("customblockhighlight.gui.picker.search"));
		searchBox.setMaxLength(128);
		searchBox.setResponder(this::onSearch);
		searchBox.setHint(Lang.c("customblockhighlight.gui.picker.search"));
		addRenderableWidget(searchBox);

		idInput = new EditBox(this.font, selectedPanelX, y2, RIGHT_W - 58, 18, Lang.c("customblockhighlight.gui.picker.id_hint"));
		idInput.setMaxLength(128);
		idInput.setHint(Lang.c("customblockhighlight.gui.picker.id_hint"));
		addRenderableWidget(idInput);

		addRenderableWidget(Button.builder(Lang.c("customblockhighlight.gui.picker.add"), b -> addFromIdBox())
				.bounds(selectedPanelX + RIGHT_W - 54, y2, 54, 18).build());
	}

	private void addFromIdBox() {
		String raw = idInput.getValue();
		if (raw == null || raw.isBlank()) {
			return;
		}
		raw = raw.trim();
		if (!raw.contains(":")) {
			raw = "minecraft:" + raw;
		}
		Identifier id = Identifier.tryParse(raw);
		if (id == null) {
			return;
		}
		if (!BlockCompat.isRealBlock(id)) {
			return;
		}
		if (!Targets.contains(id)) {
			Targets.add(id);
			Configs.saveToFile();
			BlockScanner.resetProgress();
		}
		idInput.setValue("");
	}

	/**
	 * Blocks with explosion resistance ≥ 1200 that are relevant in survival.
	 * Skips creative/operator-only blocks (barrier, command blocks, etc.).
	 */
	private void addAllBlastProof() {
		int added = 0;
		for (Block block : allBlocks) {
			float resistance;
			try {
				resistance = BlockCompat.explosionResistance(block);
			} catch (Throwable ignored) {
				continue;
			}
			if (resistance < 1200.0f) {
				continue;
			}
			// Must exist as an item the player can hold in survival-ish form
			Item item = BlockCompat.itemOf(block);
			if (item == Items.AIR) {
				continue;
			}
			Identifier id = BlockCompat.keyOf(block);
			if (id == null || Targets.contains(id) || isCreativeOnlyBlock(id)) {
				continue;
			}
			Targets.add(id);
			added++;
		}
		if (added > 0) {
			Configs.saveToFile();
			BlockScanner.resetProgress();
		}
	}

	/** Creative / operator blocks that should not appear in the survival blast-proof list. */
	private static boolean isCreativeOnlyBlock(Identifier id) {
		String path = id.getPath();
		return path.equals("barrier")
				|| path.equals("bedrock")
				|| path.equals("command_block")
				|| path.equals("chain_command_block")
				|| path.equals("repeating_command_block")
				|| path.equals("structure_block")
				|| path.equals("structure_void")
				|| path.equals("jigsaw")
				|| path.equals("light")
				|| path.equals("end_portal")
				|| path.equals("end_gateway")
				|| path.equals("test_block")
				|| path.equals("test_instance_block")
				|| path.contains("command_block");
	}

	private void onSearch(String text) {
		String q = text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
		if (q.isEmpty()) {
			filtered = new ArrayList<>(allBlocks);
		} else {
			List<Block> list = new ArrayList<>();
			for (Block block : allBlocks) {
				Identifier id = BlockCompat.keyOf(block);
				String name = BlockCompat.displayName(block).toLowerCase(Locale.ROOT);
				if (id.getPath().contains(q) || id.toString().contains(q) || name.contains(q)) {
					list.add(block);
				}
			}
			filtered = list;
		}
		scrollRow = 0;
	}

	private Block resolveBlock(Identifier id) {
		return BlockCompat.blockOr(id, Blocks.BARRIER);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);

		Map<Identifier, Integer> selected = Targets.colorMap();
		int maxScroll = Math.max(0, (filtered.size() + cols - 1) / cols - visibleRows);
		scrollRow = Math.min(scrollRow, maxScroll);

		// Left grid background
		graphics.fill(gridLeft - 3, gridTop - 3, selectedPanelX - 8, this.height - 6, 0xA00A0A12);

		Block hovered = null;
		for (int row = 0; row < visibleRows; row++) {
			for (int col = 0; col < cols; col++) {
				int index = (scrollRow + row) * cols + col;
				if (index >= filtered.size()) {
					continue;
				}
				Block block = filtered.get(index);
				int x = gridLeft + col * CELL;
				int y = gridTop + row * CELL;
				Identifier id = BlockCompat.keyOf(block);
				boolean on = selected.containsKey(id);
				graphics.fill(x, y, x + CELL - 2, y + CELL - 2, on ? 0x9040A060 : 0x80282830);
				drawItemSafe(graphics, block, x + 1, y + 1);
				if (mouseX >= x && mouseX < x + CELL - 2 && mouseY >= y && mouseY < y + CELL - 2) {
					hovered = block;
					graphics.fill(x, y, x + CELL - 2, y + CELL - 2, 0x48FFFFFF);
				}
			}
		}

		// Right panel
		graphics.fill(selectedPanelX - 5, 50, this.width - 4, this.height - 6, 0xE0101018);
		graphics.text(this.font, Lang.t("customblockhighlight.gui.picker.selected", selected.size()), selectedPanelX, 56, 0xFFE8C060, false);
		graphics.text(this.font, Lang.t("customblockhighlight.gui.picker.selected_hint"), selectedPanelX + 64, 56, 0xFF666666, false);

		List<Targets.Entry> entries = Targets.all();
		int maxListRows = Math.max(1, (this.height - listTop - 12) / ROW_H);
		listScroll = Math.min(listScroll, Math.max(0, entries.size() - maxListRows));

		Identifier tipDelete = null;
		Identifier tipColor = null;
		for (int i = listScroll; i < entries.size(); i++) {
			int row = i - listScroll;
			if (row >= maxListRows) {
				break;
			}
			Targets.Entry e = entries.get(i);
			int sy = listTop + row * ROW_H;
			int colorBoxX = selectedPanelX;
			int delBtnX = this.width - 54;
			int delBtnW = 46;

			graphics.fill(colorBoxX, sy, colorBoxX + 14, sy + 14, e.argb() | 0xFF000000);
			drawItemSafe(graphics, resolveBlock(e.id()), colorBoxX + 16, sy - 1);

			String fullId = e.id().toString();
			int maxTextW = delBtnX - (colorBoxX + 36) - 4;
			String shown = this.font.width(fullId) > maxTextW
					? this.font.plainSubstrByWidth(fullId, maxTextW - 6) + "…"
					: fullId;
			graphics.text(this.font, shown, colorBoxX + 36, sy + 3, 0xFFFFFFFF, false);

			boolean delHover = mouseX >= delBtnX && mouseX < delBtnX + delBtnW && mouseY >= sy && mouseY < sy + 16;
			graphics.fill(delBtnX, sy, delBtnX + delBtnW, sy + 16, delHover ? 0xFFB33A3A : 0xFF4A2020);
			graphics.centeredText(this.font, Lang.t("customblockhighlight.gui.picker.delete"), delBtnX + delBtnW / 2, sy + 4, 0xFFFFFF);

			if (mouseX >= colorBoxX && mouseX < colorBoxX + 14 && mouseY >= sy && mouseY < sy + 14) {
				tipColor = e.id();
			}
			if (delHover) {
				tipDelete = e.id();
			}
		}

		if (hovered != null) {
			Identifier id = BlockCompat.keyOf(hovered);
			showTip(graphics, mouseX, mouseY,
					BlockCompat.displayName(hovered),
					id.toString(),
					Lang.t(selected.containsKey(id) ? "customblockhighlight.gui.picker.tip_remove" : "customblockhighlight.gui.picker.tip_add"));
		} else if (tipColor != null) {
			showTip(graphics, mouseX, mouseY, Lang.t("customblockhighlight.gui.picker.tip_recolor"), tipColor.toString());
		} else if (tipDelete != null) {
			showTip(graphics, mouseX, mouseY, Lang.t("customblockhighlight.gui.picker.tip_delete", tipDelete));
		}
	}

	private void showTip(GuiGraphicsExtractor graphics, int mouseX, int mouseY, String... lines) {
		List<FormattedCharSequence> list = new ArrayList<>();
		for (String line : lines) {
			list.add(Component.literal(line).getVisualOrderText());
		}
		graphics.setTooltipForNextFrame(this.font, list, mouseX, mouseY);
	}

	private static void drawItemSafe(GuiGraphicsExtractor graphics, Block block, int x, int y) {
		try {
			ItemStack stack = stackFor(block);
			if (stack != null && !stack.isEmpty()) {
				graphics.item(stack, x, y);
				return;
			}
		} catch (Throwable ignored) {
			// 26.2 标题界面物品组件尚未绑定等情况下 ItemStack 构造可能抛异常：退回色块，避免整屏崩溃
		}
		graphics.fill(x + 4, y + 4, x + 12, y + 12, 0xFF7A7A8A);
	}

	private static ItemStack stackFor(Block block) {
		if (block == null) {
			return new ItemStack(Items.BARRIER);
		}
		Item item = BlockCompat.itemOf(block);
		if (item == Items.AIR) {
			return new ItemStack(Items.BARRIER);
		}
		return new ItemStack(item);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
		double mouseX = event.x();
		double mouseY = event.y();
		if (event.button() != 0) {
			return super.mouseClicked(event, doubled);
		}

		List<Targets.Entry> entries = Targets.all();
		int maxListRows = Math.max(1, (this.height - listTop - 12) / ROW_H);
		for (int i = listScroll; i < entries.size(); i++) {
			int row = i - listScroll;
			if (row >= maxListRows) {
				break;
			}
			Targets.Entry e = entries.get(i);
			int sy = listTop + row * ROW_H;
			int colorBoxX = selectedPanelX;
			int delBtnX = this.width - 54;
			int delBtnW = 46;
			if (mouseX >= delBtnX && mouseX < delBtnX + delBtnW && mouseY >= sy && mouseY < sy + 16) {
				Targets.remove(e.id());
				Configs.saveToFile();
				BlockScanner.resetProgress();
				return true;
			}
			if (mouseX >= colorBoxX && mouseX < colorBoxX + 14 && mouseY >= sy && mouseY < sy + 16) {
				Targets.setColor(e.id(), nextPreset(e.argb()));
				Configs.saveToFile();
				return true;
			}
		}

		for (int row = 0; row < visibleRows; row++) {
			for (int col = 0; col < cols; col++) {
				int index = (scrollRow + row) * cols + col;
				if (index >= filtered.size()) {
					continue;
				}
				int x = gridLeft + col * CELL;
				int y = gridTop + row * CELL;
				if (mouseX >= x && mouseX < x + CELL - 2 && mouseY >= y && mouseY < y + CELL - 2) {
					Targets.toggle(BlockCompat.keyOf(filtered.get(index)));
					Configs.saveToFile();
					BlockScanner.resetProgress();
					return true;
				}
			}
		}
		return super.mouseClicked(event, doubled);
	}

	private static int nextPreset(int current) {
		for (int i = 0; i < PRESETS.length; i++) {
			if (PRESETS[i] == current) {
				return PRESETS[(i + 1) % PRESETS.length];
			}
		}
		return PRESETS[0];
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		if (mouseX >= selectedPanelX - 6) {
			List<Targets.Entry> entries = Targets.all();
			int maxListRows = Math.max(1, (this.height - listTop - 12) / ROW_H);
			int max = Math.max(0, entries.size() - maxListRows);
			if (scrollY > 0) {
				listScroll = Math.max(0, listScroll - 1);
			} else if (scrollY < 0) {
				listScroll = Math.min(max, listScroll + 1);
			}
			return true;
		}
		int maxScroll = Math.max(0, (filtered.size() + cols - 1) / cols - visibleRows);
		if (scrollY > 0) {
			scrollRow = Math.max(0, scrollRow - 1);
		} else if (scrollY < 0) {
			scrollRow = Math.min(maxScroll, scrollRow + 1);
		}
		return true;
	}

	@Override
	public void onClose() {
		Configs.saveToFile();
		if (this.minecraft != null) {
			this.minecraft.gui.setScreen(parent);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
