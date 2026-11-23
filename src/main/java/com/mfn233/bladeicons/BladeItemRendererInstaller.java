package com.mfn233.bladeicons;

import net.minecraft.client.renderer.tileentity.TileEntityItemStackRenderer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

/**
 * 把所有拔刀剑物品的 GUI 渲染器换成本 mod 的包装器。
 * 使用原版公开 API（Item#setTileEntityItemStackRenderer），不触碰 SlashBlade 内部实现。
 */
@SideOnly(Side.CLIENT)
public final class BladeItemRendererInstaller {

    private static final java.util.List<Item> WRAPPED = new java.util.ArrayList<Item>();

    private BladeItemRendererInstaller() {
    }

    public static void install() {
        int replaced = 0;
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation name = item.getRegistryName();
            if (name == null) {
                continue;
            }
            if (!isBladeItem(item, name)) {
                continue;
            }
            TileEntityItemStackRenderer current = item.getTileEntityItemStackRenderer();
            if (current == null || current instanceof BladeItemRenderer) {
                continue;
            }
            item.setTileEntityItemStackRenderer(new BladeItemRenderer(current));
            WRAPPED.add(item);
            replaced++;
            if (BladeIconConfig.debug) {
                BladeIcons.LOGGER.info("wrapped renderer for {} ({})", name, current.getClass().getName());
            }
        }
        BladeIcons.LOGGER.info("BladeIcons: replaced GUI item renderer on {} slashblade item(s)", replaced);
    }

    /**
     * 判定一个物品是不是拔刀剑的刀。
     * 注册名不一定含 "slashblade"（神秘之拔刀剑、拟态等附属用自己的命名空间），
     * 所以同时检查继承链：只要祖先里有 slashblade 包下的类就算。
     */
    /**
     * 这些不是刀，只是同一批 mod 里的材料 / 容器 / 展示物品。
     * base 包下 slashblade 相关物品全被 getSubItems 枚举出来，不排除会把刀魂当成刀烘。
     */
    /**
     * 默认排除项：只排除确定不是刀的（刀魂、材料）。
     * 注意不能排除 wrapper —— 那是"包装状态的刀"，本身就是刀（利刀无名 / 无铭 系列）。
     * 完整列表可在 config 的 blacklist 里改。
     */
    private static final String[] DEFAULT_NOT_BLADES = {
            "proudsoul", "fpn_core", "ofuda", "fluorite",
            "sphere", "ingot", "crystal", "bladesoul"
    };

    private static boolean isNotBlade(ResourceLocation name) {
        String path = name.getPath().toLowerCase();
        String full = name.toString().toLowerCase();
        for (String bad : BladeIconConfig.getBlacklist()) {
            if (path.contains(bad) || full.contains(":" + bad)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBladeItem(Item item, ResourceLocation name) {
        if (isNotBlade(name)) {
            return false;   // 刀魂、符纸、材料等不算刀
        }
        if (name.toString().toLowerCase().contains("slashblade")) {
            return true;
        }
        Class<?> c = item.getClass();
        while (c != null && c != Object.class) {
            String cn = c.getName().toLowerCase();
            if (cn.contains("slashblade") || cn.contains("slashblades")) {
                return true;
            }
            c = c.getSuperclass();
        }
        return false;
    }

    /** 把所有拔刀剑物品的子物品（即每一把具体的刀）都排进烘焙队列 */
    public static int enqueueAll() {
        int queued = 0;
        for (ItemStack stack : collectAll()) {
            String key = BladeIconRenderer.keyOf(stack);
            if (key == null || BladeIconBaker.fileFor(key).isFile()) {
                continue;
            }
            BladeIconRenderer.forgetKey(key);
            BladeIconBaker.enqueue(key, stack);
            queued++;
        }
        return queued;
    }

    public static int wrappedCount() {
        return WRAPPED.size();
    }

    /** 收集所有拔刀剑物品的全部子物品（每把具体的刀），供 dump / build 使用 */
    public static java.util.List<ItemStack> collectAll() {
        net.minecraft.util.NonNullList<ItemStack> list = net.minecraft.util.NonNullList.create();
        for (Item item : WRAPPED) {
            try {
                item.getSubItems(net.minecraft.creativetab.CreativeTabs.SEARCH, list);
            } catch (Throwable ignored) {
            }
        }
        return dedupe(list);
    }

    /** 同一个刀会被多个物品的 getSubItems 重复枚举，按缓存键去重 */
    private static java.util.List<ItemStack> dedupe(net.minecraft.util.NonNullList<ItemStack> raw) {
        java.util.List<ItemStack> out = new java.util.ArrayList<ItemStack>();
        java.util.Set<String> seen = new java.util.HashSet<String>();
        for (ItemStack stack : raw) {
            String key = BladeIconRenderer.keyOf(stack);
            if (key == null) {
                continue;
            }
            if (seen.add(key)) {
                out.add(stack);
            }
        }
        return out;
    }
}
