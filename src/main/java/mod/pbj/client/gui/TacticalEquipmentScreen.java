package mod.pbj.client.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import mod.pbj.inventory.TacticalEquipmentContainerMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class TacticalEquipmentScreen extends AbstractContainerScreen<TacticalEquipmentContainerMenu> {
    private static final ResourceLocation INVENTORY_TEXTURE =
        new ResourceLocation("minecraft", "textures/gui/container/inventory.png");

    public TacticalEquipmentScreen(TacticalEquipmentContainerMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
        this.titleLabelX = 97;
        this.titleLabelY = 8;
        this.inventoryLabelX = 8;
        int customSlots = menu.getEquipmentHandler().getSlots();
        this.inventoryLabelY = customSlots * 18;
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderTexture(0, INVENTORY_TEXTURE);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        int x = this.leftPos;
        int y = this.topPos;
        guiGraphics.blit(INVENTORY_TEXTURE, x, y, 0, 0, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }
}
