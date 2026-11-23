package com.mfn233.bladeicons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.ItemStack;

/**
 * 包住拔刀剑原有的 TileEntityItemStackRenderer：
 * 在物品界面（有 GUI 打开）时改画烘焙图标，其它场合原样委托。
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
        // 只在物品界面里替换；世界中的掉落物、展示框仍然用 3D 模型
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen == null) {
            return false;
        }
        BladeIconRenderer.guiCalls++;
        return BladeIconRenderer.tryDrawIcon(stack, 0, 0);
    }
}