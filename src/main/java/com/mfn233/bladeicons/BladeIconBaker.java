package com.mfn233.bladeicons;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

/**
 * 把一把刀渲染进离屏缓冲，读像素存成 PNG。
 * 每帧只处理一张，避免卡顿。
 */
public final class BladeIconBaker {

    /** 烘焙覆盖的范围（槽位单位）：1.5 个槽位，留出原版渲染溢出的部分 */
    public static final float AREA = 24.0F;
    /** 物品在烘焙画布里的起点，使 16x16 的槽位正好居中 */
    public static final int MARGIN = 4;

    private static final LinkedList<Object[]> QUEUE = new LinkedList<Object[]>();
    private static final java.util.Map<String, Long> ENQUEUED_AT = new java.util.HashMap<String, Long>();
    private static final Set<String> PENDING = new HashSet<String>();
    private static boolean baking = false;
    /** 待核验的图标：key -> 核验时刻 */
    private static final java.util.Map<String, Long> VERIFY = new java.util.HashMap<String, Long>();
    /** 核验时需要的 ItemStack 快照 */
    private static final java.util.Map<String, ItemStack> VERIFY_STACK = new java.util.HashMap<String, ItemStack>();

    private BladeIconBaker() {
    }

    public static boolean isBaking() {
        return baking;
    }

    public static int pendingCount() {
        return PENDING.size();
    }

    public static void enqueue(String key, ItemStack stack) {
        if (PENDING.add(key)) {
            QUEUE.add(new Object[]{key, stack.copy()});
            ENQUEUED_AT.put(key, System.currentTimeMillis());
        }
    }

    public static File dir() {
        return new File(Minecraft.getMinecraft().gameDir, "config/mfn_bladeicons/icons");
    }

    public static File fileFor(String key) {
        return new File(dir(), key + ".png");
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        processVerify();
        if (QUEUE.isEmpty()) {
            return;
        }
        if (Minecraft.getMinecraft().player == null || Minecraft.getMinecraft().world == null) {
            return;
        }
        Object[] job = QUEUE.peek();
        if (job == null) { return; }
        Long at = ENQUEUED_AT.get((String) job[0]);
        if (at != null && System.currentTimeMillis() - at < BladeIconConfig.bakeDelayMs) {
            return;   // 等刀和贴图加载完再烘
        }
        QUEUE.poll();
        ENQUEUED_AT.remove((String) job[0]);
        if (job == null) {
            return;
        }
        String key = (String) job[0];
        ItemStack stack = (ItemStack) job[1];
        try {
            if (bake(key, stack)) {
                if (BladeIconConfig.debug) {
                    BladeIcons.LOGGER.info("Baked {}", key);
                }
            } else {
                BladeIconRenderer.onFailed(key);
            }
        } catch (Throwable t) {
            BladeIconRenderer.onFailed(key);
            BladeIcons.LOGGER.warn("Bake failed for " + key, t);
        }
        PENDING.remove(key);
    }

    /** 清空队列（命令用） */
    public static List<String> drainQueue() {
        List<String> keys = new ArrayList<String>();
        for (Object[] job : QUEUE) {
            keys.add((String) job[0]);
        }
        QUEUE.clear();
        PENDING.clear();
        return keys;
    }

    public static boolean bake(String key, ItemStack stack) throws Exception {
        Minecraft mc = Minecraft.getMinecraft();
        int size = BladeIconConfig.size;

        Framebuffer fb = new Framebuffer(size, size, true);
        fb.setFramebufferFilter(GL11.GL_NEAREST);
        fb.bindFramebuffer(true);

        GlStateManager.clearColor(0.0F, 0.0F, 0.0F, 0.0F);
        GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);

        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        GlStateManager.ortho(0.0D, AREA, AREA, 0.0D, 1000.0D, 3000.0D);

        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.pushMatrix();
        GlStateManager.loadIdentity();
        // 关键：GUI 正交投影的可见 z 是 [-3000, -1000]，
        // 必须像 EntityRenderer#setupOverlayRendering 那样把坐标系推到 -2000，
        // 否则 z=0~100 的物品会被近/远裁剪面切掉，结果只剩清屏色（全黑/全透明）。
        GlStateManager.translate(0.0F, 0.0F, -2000.0F);
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        GlStateManager.enableDepth();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(770, 771, 1, 0);
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        baking = true;
        try {
            // 预热：第一次渲染会触发模型与贴图加载。等它完成后再画第二次，
            // 否则会拍到"还没加载出来"的空壳（空心菱形就是这么来的）。
            mc.getRenderItem().renderItemIntoGUI(stack, MARGIN, MARGIN);
            GlStateManager.clear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            mc.getRenderItem().renderItemIntoGUI(stack, MARGIN, MARGIN);
        } finally {
            baking = false;
        }

        ByteBuffer buffer = BufferUtils.createByteBuffer(size * size * 4);
        GL11.glReadPixels(0, 0, size, size, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);

        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        GlStateManager.matrixMode(GL11.GL_PROJECTION);
        GlStateManager.popMatrix();
        GlStateManager.matrixMode(GL11.GL_MODELVIEW);
        GlStateManager.popMatrix();

        fb.unbindFramebuffer();
        mc.getFramebuffer().bindFramebuffer(true);
        GlStateManager.viewport(0, 0, mc.displayWidth, mc.displayHeight);
        GlStateManager.enableTexture2D();
        GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);

        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int i = ((size - 1 - y) * size + x) * 4;   // 垂直翻转
                int r = buffer.get(i) & 0xFF;
                int g = buffer.get(i + 1) & 0xFF;
                int b = buffer.get(i + 2) & 0xFF;
                int a = buffer.get(i + 3) & 0xFF;
                image.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        fb.deleteFramebuffer();

        File file = fileFor(key);
        File parent = file.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            return false;
        }
        ImageIO.write(image, "PNG", file);
        writeSignature(key, BladeIconRenderer.signatureOf(stack));
        BladeIconRenderer.onBaked(key);
        // 安排一次核验：如果那时模型/贴图才真正加载完，二次烘焙结果会不同，用新的覆盖
        if (BladeIconConfig.verifyDelayMs > 0) {
            VERIFY.put(key, System.currentTimeMillis() + BladeIconConfig.verifyDelayMs);
            VERIFY_STACK.put(key, stack.copy());
        }
        return true;
    }

    private static void processVerify() {
        if (VERIFY.isEmpty()) {
            return;
        }
        long now = System.currentTimeMillis();
        // 先收集到期的键：bake() 会往 VERIFY 里再写，不能在遍历中直接处理
        java.util.List<String> due = new java.util.ArrayList<String>();
        for (java.util.Map.Entry<String, Long> e : VERIFY.entrySet()) {
            if (now >= e.getValue()) {
                due.add(e.getKey());
            }
        }
        for (String key : due) {
            VERIFY.remove(key);
            ItemStack stack = VERIFY_STACK.remove(key);
            if (stack == null) {
                continue;
            }
            File target = fileFor(key);
            byte[] before = readBytes(target);
            try {
                if (bake(key, stack)) {
                    byte[] after = readBytes(target);
                    if (before != null && after != null && !java.util.Arrays.equals(before, after)) {
                        BladeIcons.LOGGER.info("[BladeIcons] icon updated on verify: {}", key);
                    }
                }
            } catch (Throwable t) {
                BladeIcons.LOGGER.warn("Verify bake failed for " + key, t);
            }
        }
    }
    private static byte[] readBytes(File f) {
        try {
            return java.nio.file.Files.readAllBytes(f.toPath());
        } catch (Exception e) {
            return null;
        }
    }

    private static File sigFile(String key) {
        return new File(dir(), key + ".sig");
    }

    public static void writeSignature(String key, String signature) {
        try {
            File f = sigFile(key);
            File parent = f.getParentFile();
            if (parent != null && !parent.isDirectory()) {
                parent.mkdirs();
            }
            java.nio.file.Files.write(f.toPath(),
                    (signature == null ? "" : signature).getBytes(java.nio.charset.StandardCharsets.UTF_8));
        } catch (Exception ignored) {
        }
    }

    /** 图标文件是否属于这把刀 */
    public static boolean signatureMatches(String key, String signature) {
        File f = sigFile(key);
        if (!new File(dir(), key + ".png").isFile()) {
            return true;   // 还没有图标，交给正常流程
        }
        if (!f.isFile()) {
            return false;  // 旧版本没有旁注 → 视为不匹配，重烘
        }
        try {
            String stored = new String(java.nio.file.Files.readAllBytes(f.toPath()),
                    java.nio.charset.StandardCharsets.UTF_8).trim();
            return stored.equals(signature == null ? "" : signature.trim());
        } catch (Exception e) {
            return false;
        }
    }

    /** 作废一个图标（删 PNG 与旁注） */
    public static void invalidate(String key) {
        File png = new File(dir(), key + ".png");
        File sig = sigFile(key);
        if (png.isFile()) {
            png.delete();
        }
        if (sig.isFile()) {
            sig.delete();
        }
    }
}
