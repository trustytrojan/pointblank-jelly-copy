package mod.pbj.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import mod.pbj.inventory.TacticalEquipmentContainerMenu;
import mod.pbj.tactical.TacticalSlotDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public class TacticalEquipmentScreen extends AbstractContainerScreen<TacticalEquipmentContainerMenu> {
	private static final int IMAGE_WIDTH = 248;
	private static final int IMAGE_HEIGHT = 256;
	private static final int PANEL_MARGIN = 12;
	private static final int PREVIEW_X = 104;
	private static final int PREVIEW_Y = 32;
	private static final int PREVIEW_WIDTH = 64;
	private static final int PREVIEW_HEIGHT = 96;
	private static final int PREVIEW_SCALE = 48;
	private static final int INVENTORY_START_X = 43;
	private static final int INVENTORY_START_Y = 170;
	private static final int HOTBAR_OFFSET = 58;
	private static final int TITLE_X = 16;
	private static final int TITLE_Y = 16;
	private static final int INVENTORY_LABEL_X = INVENTORY_START_X + 2;
	private static final int INVENTORY_LABEL_Y = INVENTORY_START_Y - 14;

	public TacticalEquipmentScreen(
		TacticalEquipmentContainerMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
		this.imageWidth = IMAGE_WIDTH;
		this.imageHeight = IMAGE_HEIGHT;
	}

	@Override
	protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		int x = this.leftPos;
		int y = this.topPos;

		// Main background panels
		guiGraphics.fillGradient(
			x,
			y,
			x + this.imageWidth,
			y + this.imageHeight,
			0xEE101010,
			0xF0101010);
		guiGraphics.fill(
			x + PANEL_MARGIN,
			y + PANEL_MARGIN,
			x + this.imageWidth - PANEL_MARGIN,
			y + INVENTORY_START_Y - 24,
			0xFF191919);

		// Player inventory panels
		int inventoryPanelX = x + INVENTORY_START_X;
		int inventoryPanelY = y + INVENTORY_START_Y;
		int panelWidth = 9 * 18;
		guiGraphics.fill(
			inventoryPanelX - 6,
			inventoryPanelY - 6,
			inventoryPanelX + panelWidth + 6,
			inventoryPanelY + 3 * 18 + 6,
			0xFF1C1C1C);
		guiGraphics.fill(
			inventoryPanelX - 4,
			inventoryPanelY - 4,
			inventoryPanelX + panelWidth + 4,
			inventoryPanelY + 3 * 18 + 4,
			0xFF0E0E0E);

		int hotbarY = inventoryPanelY + HOTBAR_OFFSET;
		guiGraphics.fill(
			inventoryPanelX - 6, hotbarY - 6, inventoryPanelX + panelWidth + 6, hotbarY + 18 + 6, 0xFF1C1C1C);
		guiGraphics.fill(
			inventoryPanelX - 4, hotbarY - 4, inventoryPanelX + panelWidth + 4, hotbarY + 18 + 4, 0xFF0E0E0E);

		// Slot frames
		for (TacticalSlotDefinition definition : this.menu.getSlotDefinitions()) {
			int slotX = x + definition.uiX();
			int slotY = y + definition.uiY();
			guiGraphics.fill(slotX - 2, slotY - 2, slotX + 18, slotY + 18, 0xFF3F3F3F);
			guiGraphics.fill(slotX - 1, slotY - 1, slotX + 17, slotY + 17, 0xFF202020);
		}

		// Player preview frame
		int previewLeft = x + PREVIEW_X;
		int previewTop = y + PREVIEW_Y;
		guiGraphics.fill(previewLeft - 3, previewTop - 3, previewLeft + PREVIEW_WIDTH + 3, previewTop + PREVIEW_HEIGHT + 3, 0xFF3F3F3F);
		guiGraphics.fill(previewLeft, previewTop, previewLeft + PREVIEW_WIDTH, previewTop + PREVIEW_HEIGHT, 0xFF0C0C0C);

		// Player preview entity
		InventoryScreen.renderEntityInInventoryFollowsMouse(
			guiGraphics,
			previewLeft + PREVIEW_WIDTH / 2,
			previewTop + PREVIEW_HEIGHT - 10,
			PREVIEW_SCALE,
			(float)(previewLeft + PREVIEW_WIDTH / 2) - mouseX,
			(float)(previewTop + PREVIEW_HEIGHT / 2) - mouseY,
			this.minecraft.player);
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		this.renderBackground(guiGraphics);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
		this.renderTooltip(guiGraphics, mouseX, mouseY);
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		guiGraphics.drawString(this.font, this.title, TITLE_X, TITLE_Y, 0xFFD0D0D0, false);
		guiGraphics.drawString(this.font, this.playerInventoryTitle, INVENTORY_LABEL_X, INVENTORY_LABEL_Y, 0xFFA0A0A0, false);
	}
}
