package com.mfn233.bladeicons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.item.ItemStack;

/**
 * 决定"这一次物品渲染要不要换成烘焙图标"。
 *
 * 之前的两种做法都失败过：
 *   1. 看"有没有打开界面" → 生存物品栏、手持、人物模型全被替换
 *   2. 看"容器槽位画完了没有" → JEI 的列表和配方页都在槽位之后画，分不开
 *
 * 现在改成**看调用栈**：谁在画这一笔。
 *   - 栈里有 mezz.jei.gui.overlay.* → JEI 物品列表 → 图标
 *   - 栈里有 mezz.jei.gui.recipes.* → JEI 配方页 → 模型
 *   - 创造模式物品栏 → 图标
 *   - 其它一切 → 模型
 *
 * 这是唯一能区分"同一个界面里，列表用图标、配方页用模型"的信号。
 * 代价是每次物品绘制要取一次栈，所以只在"界面打开 && 不是创造栏"时才做。
 */
public final class RenderPolicy {

    public static final String ALL_GUI = "ALL_GUI";
    public static final String CREATIVE_ONLY = "CREATIVE_ONLY";
    public static final String CREATIVE_AND_JEI = "CREATIVE_AND_JEI";

    private static final String JEI_LIST_PKG = "mezz.jei.gui.overlay.";
    private static final String JEI_RECIPE_PKG = "mezz.jei.gui.recipes.";

    private RenderPolicy() {
    }

    public static boolean shouldSubstitute(Minecraft mc, ItemStack stack) {
        if (mc == null || stack == null || mc.currentScreen == null) {
            return false;
        }
        String policy = BladeIconConfig.policy;

        if (ALL_GUI.equals(policy)) {
            return true;
        }
        boolean creative = mc.currentScreen instanceof GuiContainerCreative;
        if (CREATIVE_ONLY.equals(policy)) {
            return creative;
        }
        // 默认 CREATIVE_AND_JEI
        if (creative) {
            return true;
        }
        if (!isDrawnByJeiList()) {
            return false;
        }
        // 可选：破损的刀仍然显示模型
        if (BladeIconConfig.skipDamaged && stack.isItemStackDamageable() && stack.getItemDamage() > 0) {
            return false;
        }
        return true;
    }

    /**
     * 当前这次物品绘制是不是由 JEI 的"物品列表/网格"发起的。
     * 只看前 40 帧，越靠近栈顶越可能是我们要找的调用者。
     */
    private static boolean isDrawnByJeiList() {
        StackTraceElement[] stack;
        try {
            stack = Thread.currentThread().getStackTrace();
        } catch (Throwable t) {
            return false;
        }
        int limit = Math.min(stack.length, 40);
        for (int i = 0; i < limit; i++) {
            String cn = stack[i].getClassName();
            if (cn.startsWith(JEI_LIST_PKG)) {
                return true;
            }
            if (cn.startsWith(JEI_RECIPE_PKG)) {
                return false;   // 配方页：明确不是列表，用模型
            }
        }
        return false;
    }
}
