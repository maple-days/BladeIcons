package com.mfn233.bladeicons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.item.ItemStack;

/**
 * 决定"这一次物品渲染要不要换成烘焙图标"。
 *
 * 之前只要打开了任何界面就替换，结果生存物品栏、工作台、甚至物品栏背景里的人物模型
 * 也被换成了一张贴图。现在改成按"谁在画"来判断：
 *
 *   - 创造模式物品栏  → 图标
 *   - JEI / HEI 面板（事件括号内）→ 图标
 *   - 其它一切（生存物品栏、容器、掉落物、手持、玩家模型）→ 原 3D 模型
 */
public final class RenderPolicy {

    public static final String ALL_GUI = "ALL_GUI";
    public static final String CREATIVE_ONLY = "CREATIVE_ONLY";
    public static final String CREATIVE_AND_JEI = "CREATIVE_AND_JEI";

    private RenderPolicy() {
    }

    /** 是否应该用图标替换（true = 贴图，false = 交给原渲染器） */
    public static boolean shouldSubstitute(Minecraft mc, ItemStack stack) {
        if (mc == null || stack == null) {
            return false;
        }
        String policy = BladeIconConfig.policy;

        if (ALL_GUI.equals(policy)) {
            return mc.currentScreen != null;
        }
        boolean creative = mc.currentScreen instanceof GuiContainerCreative;
        if (CREATIVE_ONLY.equals(policy)) {
            return creative;
        }
        // 默认 CREATIVE_AND_JEI
        if (creative) {
            return true;
        }
        if (!RenderContext.inJei) {
            return false;
        }
        // 可选：破损的刀仍然显示模型，方便一眼看出状态
        if (BladeIconConfig.skipDamaged && stack.isItemStackDamageable() && stack.getItemDamage() > 0) {
            return false;
        }
        return true;
    }
}
