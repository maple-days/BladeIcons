package com.mfn233.bladeicons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import org.lwjgl.opengl.GL11;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 在物品界面用烘焙好的图标替代拔刀剑的 3D 渲染。
 */
public final class BladeIconRenderer {

    private static final Map<String, ResourceLocation> ICONS = new HashMap<String, ResourceLocation>();
    private static final Set<String> QUEUED = new HashSet<String>();
    private static final Set<String> BROKEN = new HashSet<String>();
    /** 失败键 -> 下次允许重试的时刻，避免每帧都去读一个注定失败的文件 */
    private static final java.util.Map<String, Long> RETRY_AFTER = new java.util.HashMap<String, Long>();

    /** 诊断计数：GUI 里被调用次数 / 真正画了图标的次数 */
    public static int guiCalls = 0;
    public static int iconDraws = 0;
    public static int loadAttempts = 0;
    public static int loadFails = 0;
    public static int drawErrors = 0;

    private BladeIconRenderer() {
    }

    /** 返回 true 表示已经用图标画完，调用方应取消原渲染 */
    public static boolean tryDrawIcon(ItemStack stack, int x, int y) {
        if (!BladeIconConfig.enabled || BladeIconBaker.isBaking()) {
            return false;
        }
        String key = keyOf(stack);
        if (key == null) {
            return false;
        }
        Long retryAt = RETRY_AFTER.get(key);
        if (retryAt != null && System.currentTimeMillis() < retryAt) {
            return false;   // 退避中：这一帧不再尝试读文件
        }
        // 归属校验：文件里记的签名必须和当前这把刀一致，否则说明撞车了
        if (!BladeIconBaker.signatureMatches(key, signatureOf(stack))) {
            ICONS.remove(key);
            BladeIconBaker.invalidate(key);
            return false;
        }
        ResourceLocation rl = ICONS.get(key);
        if (rl == null) {
            // 注意：BROKEN 只用于"不要反复重烘"，绝不能阻止"再试一次加载"。
            // 文件写成功之后必须能读到，否则一旦失败过就永久黑掉。
            loadAttempts++;
            rl = load(key);
            if (rl == null) {
                loadFails++;
                RETRY_AFTER.put(key, System.currentTimeMillis() + 30000L);   // 30 秒后再试
                if (BladeIconConfig.autoBake && !BROKEN.contains(key) && !QUEUED.contains(key)) {
                    QUEUED.add(key);
                    BladeIconBaker.enqueue(key, stack);
                }
                return false;   // 回退原 3D 渲染
            }
            ICONS.put(key, rl);
        }
        try {
            draw(rl, x, y);
        } catch (Throwable t) {
            drawErrors++;
            if (drawErrors <= 5) {
                BladeIcons.LOGGER.warn("Icon draw failed (" + drawErrors + ")", t);
            }
            return false;
        }
        iconDraws++;
        return true;
    }

    private static void draw(ResourceLocation rl, int x, int y) {
        Minecraft mc = Minecraft.getMinecraft();
        // 用私有 BufferBuilder：
        // 1) 不能用 Tessellator.getInstance()，原版 RenderItem 正占着它（Already tesselating）
        // 2) 不能用 glBegin 立即模式，Nothirium/RenderLib 的 Core Profile 下它静默失效
        BufferBuilder buf = new BufferBuilder(256);
        GlStateManager.pushMatrix();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableLighting();
        GlStateManager.disableCull();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        mc.getTextureManager().bindTexture(rl);

        // TEISR 上游变换：translate(8,8) + scale(1,-1) + scale(16,16)
        // 烘焙覆盖 24 单位 = 1.5 槽位，所以贴图边长对应 1.5 个槽位
        float s = 0.75F * BladeIconConfig.iconScale;
        float cx = BladeIconConfig.iconOffsetX;
        float cy = BladeIconConfig.iconOffsetY;
        buf.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX_COLOR);
        buf.pos(cx - s, cy - s, 0.0D).tex(0.0F, 1.0F).color(255, 255, 255, 255).endVertex();
        buf.pos(cx - s, cy + s, 0.0D).tex(0.0F, 0.0F).color(255, 255, 255, 255).endVertex();
        buf.pos(cx + s, cy + s, 0.0D).tex(1.0F, 0.0F).color(255, 255, 255, 255).endVertex();
        buf.pos(cx + s, cy - s, 0.0D).tex(1.0F, 1.0F).color(255, 255, 255, 255).endVertex();
        buf.finishDrawing();
        new net.minecraft.client.renderer.WorldVertexBufferUploader().draw(buf);



        GlStateManager.enableCull();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
        GlStateManager.disableBlend();
        GlStateManager.popMatrix();
    }
    private static ResourceLocation load(String key) {
        File file = BladeIconBaker.fileFor(key);
        if (!file.isFile()) {
            return null;
        }
        try {
            BufferedImage image = ImageIO.read(file);
            if (image == null) {
                return null;
            }
            DynamicTexture tex = new DynamicTexture(image);
            ResourceLocation rl = new ResourceLocation(Tags.MOD_ID, "icons/" + key);
            Minecraft.getMinecraft().getTextureManager().loadTexture(rl, tex);
            return rl;
        } catch (Exception e) {
            BladeIcons.LOGGER.warn("Failed to load icon {}: {}", key, e.toString());
            return null;
        }
    }

    public static void forgetKey(String key) {
        BROKEN.remove(key);
        ICONS.remove(key);
        QUEUED.remove(key);
    }

    /** 烘焙成功后调用，让下一帧立刻用上 */
    public static void onBaked(String key) {
        QUEUED.remove(key);
        BROKEN.remove(key);
        ICONS.remove(key);
    }

    public static void onFailed(String key) {
        QUEUED.remove(key);
        BROKEN.add(key);
    }

    /**
     * 缓存键：刀的唯一身份是 NBT 里的 ModelName + TextureName（所有刀共用同一个物品）。
     */
    /** 图标"身份签名"：只取稳定字段，避免 KillCount 之类跟着变化 */
    public static String signatureOf(ItemStack stack) {
        if (stack == null || stack.getItem() == null) {
            return null;
        }
        ResourceLocation reg = stack.getItem().getRegistryName();
        if (reg == null) {
            return null;
        }
        String model = "";
        String texture = "";
        String display = "";
        if (stack.hasTagCompound()) {
            net.minecraft.nbt.NBTTagCompound tag = stack.getTagCompound();
            if (tag != null) {
                model = tag.getString("ModelName");
                texture = tag.getString("TextureName");
                // 显示名里可能带击杀数/耀魂等会变的数字，不能进签名，否则同把刀会反复失效重烘
                display = "";
            }
        }
        return reg.toString() + "|" + stack.getMetadata() + "|" + model + "|" + texture + "|" + display;
    }

    /**
     * 缓存键。用签名的哈希 + 可读前缀，确保"不同刀 = 不同键"，
     * 之前的实现只拼 ModelName+TextureName，导致没有这两个字段的刀全部撞在一起
     * （表现就是一堆刀显示同一个刀魂图标）。
     */
    public static String keyOf(ItemStack stack) {
        String sig = signatureOf(stack);
        if (sig == null) {
            return null;
        }
        String full = stack.getItem().getRegistryName().toString().toLowerCase();
        if (!full.contains("slashblade") && !isSlashBladeClass(stack.getItem().getClass())) {
            return null;
        }
        String prefix = sanitize(full);
        if (prefix.length() > 40) {
            prefix = prefix.substring(0, 40);
        }
        return prefix + "__" + Integer.toHexString(sig.hashCode());
    }

    private static boolean isSlashBladeClass(Class<?> c) {
        while (c != null && c != Object.class) {
            String n = c.getName().toLowerCase();
            if (n.contains("slashblade")) {
                return true;
            }
            c = c.getSuperclass();
        }
        return false;
    }
    /** 转成合法的资源路径（小写、只保留 a-z0-9._-） */
    public static String sanitize(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "none";
        }
        String s = raw.toLowerCase();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '.' || c == '_' || c == '-') {
                sb.append(c);
            } else {
                sb.append('_');
            }
        }
        return sb.toString();
    }


}
