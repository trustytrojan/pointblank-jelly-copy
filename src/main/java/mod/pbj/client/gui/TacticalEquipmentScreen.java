package mod.pbj.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.List;
import mod.pbj.inventory.TacticalEquipmentContainerMenu;
import mod.pbj.inventory.TacticalEquipmentSlot;
import mod.pbj.mixin.SlotAccessor;
import mod.pbj.tactical.TacticalSlotDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class TacticalEquipmentScreen extends AbstractContainerScreen<TacticalEquipmentContainerMenu> {
	private static final ResourceLocation INVENTORY_TEXTURE =
		new ResourceLocation("minecraft", "textures/gui/container/inventory.png");
	private static final ResourceLocation SIDEBAR_TEXTURE =
		new ResourceLocation("pointblank", "textures/gui/sidebart.png");
	private static final ResourceLocation SLOT_TEXTURE =
		new ResourceLocation("pointblank", "textures/gui/tac_slotpng.png");
	private static final int SIDEBAR_WIDTH = TacticalEquipmentContainerMenu.SIDEBAR_WIDTH;
	private static final int SIDEBAR_PADDING = 7;
	private static final int SIDEBAR_TOP = 26;
	private static final int SLOT_SIZE = 18;
	private static final int SLOT_SPACING = 20;
	private static final int VISIBLE_SLOT_COUNT = 6;
	private static final int OFFSCREEN = -10_000;

	private final int[] visibleSlotIndices = new int[VISIBLE_SLOT_COUNT];
	private List<TacticalSlotDefinition> slotDefinitions;
	private List<TacticalEquipmentSlot> tacticalSlots;
	private int scrollOffset;
	private int maxScroll;

	public TacticalEquipmentScreen(
		TacticalEquipmentContainerMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
		this.imageWidth = SIDEBAR_WIDTH + 176;
		this.imageHeight = 166;
		this.titleLabelX = 8;
		this.titleLabelY = 10;
		this.inventoryLabelX = SIDEBAR_WIDTH + 8;
		this.inventoryLabelY = 72;
	}

	@Override
	protected void init() {
		super.init();
		this.slotDefinitions = this.menu.getSlotDefinitions();
		this.tacticalSlots = this.menu.getTacticalSlots();
		this.maxScroll = Math.max(0, this.tacticalSlots.size() - VISIBLE_SLOT_COUNT);
		Arrays.fill(this.visibleSlotIndices, -1);
		this.addRenderableWidget(
			Button.builder(Component.literal("<"), button -> this.returnToInventory())
				.bounds(this.leftPos + SIDEBAR_WIDTH - 20, this.topPos + 4, 18, 18)
				.tooltip(Tooltip.create(Component.translatable("screen.pointblank.tactical_equipment.close")))
				.build());
		this.updateVisibleSlots();
	}

	@Override
	protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		int sidebarLeft = this.leftPos;
		int sidebarTop = this.topPos;
		int sidebarRight = sidebarLeft + SIDEBAR_WIDTH;

		guiGraphics.blit(
			SIDEBAR_TEXTURE,
			sidebarLeft,
			sidebarTop,
			0,
			0,
			SIDEBAR_WIDTH,
			this.imageHeight,
			SIDEBAR_WIDTH,
			this.imageHeight);

		guiGraphics.blit(
			INVENTORY_TEXTURE,
			sidebarRight,
			this.topPos,
			0,
			0,
			176,
			166);

		this.renderSidebar(guiGraphics);
		this.renderPlayerModel(guiGraphics, mouseX, mouseY);
	}

	private void renderSidebar(GuiGraphics guiGraphics) {
		int sidebarLeft = this.leftPos + SIDEBAR_PADDING;
		int sidebarTop = this.topPos + SIDEBAR_TOP;

		for (int i = 0; i < VISIBLE_SLOT_COUNT; ++i) {
			int slotIndex = this.visibleSlotIndices[i];
			if (slotIndex == -1) {
				continue;
			}
			int slotX = sidebarLeft;
			int slotY = sidebarTop + i * SLOT_SPACING;
			guiGraphics.blit(
				SLOT_TEXTURE,
				slotX - 1,
				slotY - 1,
				0,
				0,
				SLOT_SIZE,
				SLOT_SIZE,
				SLOT_SIZE,
				SLOT_SIZE);
		}

		if (this.maxScroll > 0) {
			this.renderScrollBar(guiGraphics, sidebarTop);
		}
	}

	private void renderScrollBar(GuiGraphics guiGraphics, int sidebarTop) {
		int trackWidth = 4;
		int trackX = this.leftPos + SIDEBAR_WIDTH - 8;
		int trackHeight = VISIBLE_SLOT_COUNT * SLOT_SPACING - (SLOT_SPACING - SLOT_SIZE);

		guiGraphics.fill(trackX - 1, sidebarTop - 1, trackX + trackWidth + 1, sidebarTop + trackHeight + 1, 0xFFB4B4B4);
		guiGraphics.fill(trackX, sidebarTop, trackX + trackWidth, sidebarTop + trackHeight, 0xFFE3E3E3);

		int thumbHeight = Math.max(12, (int)(trackHeight * (VISIBLE_SLOT_COUNT / (float)this.tacticalSlots.size())));
		int thumbMaxTravel = trackHeight - thumbHeight;
		int thumbY = sidebarTop + (int)(thumbMaxTravel * (this.scrollOffset / (float)this.maxScroll));
		guiGraphics.fill(trackX, thumbY, trackX + trackWidth, thumbY + thumbHeight, 0xFFC8C8C8);
		guiGraphics.fill(trackX, thumbY, trackX + trackWidth, thumbY + 2, 0xFFFFFFFF);
		guiGraphics.fill(trackX, thumbY + thumbHeight - 2, trackX + trackWidth, thumbY + thumbHeight, 0xFFB3B3B3);
	}

	private void renderPlayerModel(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		int inventoryLeft = this.leftPos + SIDEBAR_WIDTH;
		int inventoryTop = this.topPos;
		int centerX = inventoryLeft + 51;
		int centerY = inventoryTop + 75;
		InventoryScreen.renderEntityInInventoryFollowsMouse(
			guiGraphics,
			centerX,
			centerY,
			30,
			centerX - mouseX,
			centerY - mouseY,
			this.minecraft.player);
	}

	@Override
	public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
		this.updateVisibleSlots();
		this.renderBackground(guiGraphics);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
		this.renderSidebarTooltip(guiGraphics, mouseX, mouseY);
		this.renderTooltip(guiGraphics, mouseX, mouseY);
	}

	@Override
	protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		// Intentionally left blank to match vanilla inventory style
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
		if (this.maxScroll > 0 && this.isMouseOverSidebar(mouseX, mouseY)) {
			int direction = delta > 0 ? -1 : 1;
			this.scrollOffset = Mth.clamp(this.scrollOffset + direction, 0, this.maxScroll);
			return true;
		}
		return super.mouseScrolled(mouseX, mouseY, delta);
	}

	private boolean isMouseOverSidebar(double mouseX, double mouseY) {
		int left = this.leftPos;
		int top = this.topPos;
		return mouseX >= left && mouseX < left + SIDEBAR_WIDTH && mouseY >= top && mouseY < top + this.imageHeight;
	}

	private void updateVisibleSlots() {
		this.maxScroll = Math.max(0, this.tacticalSlots.size() - VISIBLE_SLOT_COUNT);
		this.scrollOffset = Mth.clamp(this.scrollOffset, 0, this.maxScroll);
		Arrays.fill(this.visibleSlotIndices, -1);

		for (int index = 0; index < this.tacticalSlots.size(); ++index) {
			TacticalEquipmentSlot slot = this.tacticalSlots.get(index);
			SlotAccessor accessor = (SlotAccessor)slot;
			int relativeIndex = index - this.scrollOffset;
			if (relativeIndex >= 0 && relativeIndex < VISIBLE_SLOT_COUNT) {
				accessor.pointblank$setX(SIDEBAR_PADDING);
				accessor.pointblank$setY(SIDEBAR_TOP + relativeIndex * SLOT_SPACING);
				this.visibleSlotIndices[relativeIndex] = index;
			} else {
				accessor.pointblank$setX(OFFSCREEN);
				accessor.pointblank$setY(OFFSCREEN);
			}
		}
	}

	private void renderSidebarTooltip(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		Slot slot = this.hoveredSlot;
		if (slot instanceof TacticalEquipmentSlot tacticalSlot && !slot.hasItem()) {
			int slotIndex = this.tacticalSlots.indexOf(tacticalSlot);
			if (slotIndex >= 0 && slotIndex < this.slotDefinitions.size()) {
				String translationKey = "slot.pointblank.tactical." + this.slotDefinitions.get(slotIndex).id();
				Component tooltip = Component.translatable(translationKey);
				if (tooltip.getString().equals(translationKey)) {
					tooltip = Component.literal(this.slotDefinitions.get(slotIndex).id());
				}
				guiGraphics.renderTooltip(this.font, tooltip, mouseX, mouseY);
			}
		}
	}

	private void returnToInventory() {
		if (this.minecraft.player != null) {
			this.minecraft.player.closeContainer();
			this.minecraft.setScreen(new InventoryScreen(this.minecraft.player));
		}
	}
}
