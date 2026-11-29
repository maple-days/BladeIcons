package com.mfn233.bladeicons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;

/**
 * 包住拔刀剑原有的 TileEntityItemStackRenderer：
 * 只在创造模式物品栏与 JEI/HEI 面板里改画烘焙图标，其它场合原样委托（见 RenderPolicy）。
 */
public class BladeItemRenderer extends TileEntityItemStackRenderer {

    private final TileEntityItemStackRenderer delegate;

    public BladeItemRenderer(TileEntityItemStackRenderer delegate) {
        this.delegate = delegate;
    }

    @Override
    public void renderByItem(ItemStack stack) {
        if (!tryDrawIcon(stack)) {
            delegate.renderByItem(stack);
        }
    }

    @Override
    public void renderByItem(ItemStack stack, float partialTicks) {
        if (!tryDrawIcon(stack)) {
            delegate.renderByItem(stack, partialTicks);
        }
    }

    private boolean tryDrawIcon(ItemStack stack) {
        if (BladeIconBaker.isBaking()) {
            return false;
        }
        Minecraft mc = Minecraft.getMinecraft();
        BladeIconRenderer.guiCalls++;
        if (!RenderPolicy.shouldSubstitute(mc, stack)) {
            RenderContext.fallback++;
            return false;
        }
        if (!(mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainerCreative)) {
            RenderContext.jeiListHits++;
        }
        boolean ok = BladeIconRenderer.tryDrawIcon(stack, 0, 0);
        if (ok) {
            if (RenderPolicy.ALL_GUI.equals(BladeIconConfig.policy)) {
                RenderContext.subAllGui++;
            } else if (mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainerCreative) {
                RenderContext.subCreative++;
            } else {
                RenderContext.subJei++;
            }
        }
        return ok;
    }
}