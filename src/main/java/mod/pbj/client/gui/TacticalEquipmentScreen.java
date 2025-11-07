package mod.pbj.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;
import mod.pbj.inventory.TacticalEquipmentContainerMenu;
import mod.pbj.inventory.TacticalEquipmentSlot;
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
	private static final ResourceLocation SCROLL_UP_NORMAL =
		new ResourceLocation("pointblank", "textures/gui/up_bt0.png");
	private static final ResourceLocation SCROLL_UP_HOVER =
		new ResourceLocation("pointblank", "textures/gui/up_bt1.png");
	private static final ResourceLocation SCROLL_DOWN_NORMAL =
		new ResourceLocation("pointblank", "textures/gui/down_bt0.png");
	private static final ResourceLocation SCROLL_DOWN_HOVER =
		new ResourceLocation("pointblank", "textures/gui/down_bt1.png");
	private static final ResourceLocation[] ARMOR_SLOT_TEXTURES = new ResourceLocation[] {
		new ResourceLocation("minecraft", "textures/item/empty_armor_slot_helmet.png"),
		new ResourceLocation("minecraft", "textures/item/empty_armor_slot_chestplate.png"),
		new ResourceLocation("minecraft", "textures/item/empty_armor_slot_leggings.png"),
		new ResourceLocation("minecraft", "textures/item/empty_armor_slot_boots.png")
	};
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
	private Button scrollUpButton;
	private Button scrollDownButton;

	// Reflection fields for modifying Slot position
	private static Field slotXField;
	private static Field slotYField;
	
	static {
		try {
			slotXField = Slot.class.getDeclaredField("f_40219_"); // Obfuscated name for 'x'
			slotXField.setAccessible(true);
			slotYField = Slot.class.getDeclaredField("f_40220_"); // Obfuscated name for 'y'
			slotYField.setAccessible(true);
		} catch (NoSuchFieldException e) {
			throw new RuntimeException("Failed to initialize Slot position fields", e);
		}
	}
	
	private static void setSlotPosition(Slot slot, int x, int y) {
		try {
			slotXField.setInt(slot, x);
			slotYField.setInt(slot, y);
		} catch (IllegalAccessException e) {
			throw new RuntimeException("Failed to set slot position", e);
		}
	}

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
				.bounds(this.leftPos + SIDEBAR_WIDTH + 76, this.topPos + 42, 18, 18)
				.tooltip(Tooltip.create(Component.translatable("screen.pointblank.tactical_equipment.close")))
				.build());
		
		// Scroll up button (invisible but clickable)
		this.scrollUpButton = new InvisibleButton(
			this.leftPos + 5, this.topPos + 6, 26, 8,
			button -> {
				if (this.scrollOffset > 0) {
					this.scrollOffset--;
				}
			});
		this.addRenderableWidget(this.scrollUpButton);
		
		// Scroll down button (invisible but clickable)
		this.scrollDownButton = new InvisibleButton(
			this.leftPos + 5, this.topPos + 152, 26, 8,
			button -> {
				if (this.scrollOffset < this.maxScroll) {
					this.scrollOffset++;
				}
			});
		this.addRenderableWidget(this.scrollDownButton);
		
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
			sidebarLeft + 2,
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
		this.renderArmorSlotIcons(guiGraphics);
		this.renderPlayerModel(guiGraphics, mouseX, mouseY);
	}
	
	private void renderArmorSlotIcons(GuiGraphics guiGraphics) {
		for (int i = 0; i < 4; i++) {
			Slot slot = this.menu.slots.get(this.menu.getTacticalSlots().size() + i);
			if (slot != null && !slot.hasItem()) {
				guiGraphics.blit(
					ARMOR_SLOT_TEXTURES[i],
					this.leftPos + slot.x,
					this.topPos + slot.y,
					0, 0, 16, 16, 16, 16);
			}
		}
	}

	private void renderSidebar(GuiGraphics guiGraphics) {
		int sidebarLeft = this.leftPos + SIDEBAR_PADDING + 3;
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
		// Scrollbar rendering disabled - invisible scrollbar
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
		this.updateScrollButtons();
		this.renderBackground(guiGraphics);
		super.render(guiGraphics, mouseX, mouseY, partialTick);
		this.renderScrollButtons(guiGraphics, mouseX, mouseY);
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
			int relativeIndex = index - this.scrollOffset;
			if (relativeIndex >= 0 && relativeIndex < VISIBLE_SLOT_COUNT) {
				setSlotPosition(slot, SIDEBAR_PADDING + 3, SIDEBAR_TOP + relativeIndex * SLOT_SPACING);
				this.visibleSlotIndices[relativeIndex] = index;
			} else {
				setSlotPosition(slot, OFFSCREEN, OFFSCREEN);
			}
		}
	}

	private void updateScrollButtons() {
		// Keep buttons invisible - we render them manually
		// But update their active state for click detection
		this.scrollUpButton.active = this.scrollOffset > 0;
		this.scrollDownButton.active = this.scrollOffset < this.maxScroll;
	}

	private void renderScrollButtons(GuiGraphics guiGraphics, int mouseX, int mouseY) {
		RenderSystem.setShader(GameRenderer::getPositionTexShader);
		
		// Render scroll up button
		if (this.scrollUpButton.active) {
			boolean isHoveredUp = this.scrollUpButton.isMouseOver(mouseX, mouseY);
			ResourceLocation upTexture = isHoveredUp ? SCROLL_UP_HOVER : SCROLL_UP_NORMAL;
			guiGraphics.blit(
				upTexture,
				this.leftPos + 5,
				this.topPos + 6,
				0, 0, 26, 8, 26, 8);
		}
		
		// Render scroll down button
		if (this.scrollDownButton.active) {
			boolean isHoveredDown = this.scrollDownButton.isMouseOver(mouseX, mouseY);
			ResourceLocation downTexture = isHoveredDown ? SCROLL_DOWN_HOVER : SCROLL_DOWN_NORMAL;
			guiGraphics.blit(
				downTexture,
				this.leftPos + 5,
				this.topPos + 152,
				0, 0, 26, 8, 26, 8);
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

	// Invisible button that doesn't render itself
	private static class InvisibleButton extends Button {
		public InvisibleButton(int x, int y, int width, int height, OnPress onPress) {
			super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
		}

		@Override
		public void renderWidget(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
			// Don't render anything - we handle rendering elsewhere
		}
	}
}
