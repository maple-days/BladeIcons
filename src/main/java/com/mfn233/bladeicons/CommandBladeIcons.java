package com.mfn233.bladeicons;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;

import java.io.File;
import java.io.PrintWriter;
import java.util.Collections;
import java.util.List;

/**
 * 客户端命令。刻意用 if/else 链而不是 switch：
 * 之前多次用脚本往 switch 里插分支，brace 嵌套出过错，导致 case 永远匹配不到。
 */
public class CommandBladeIcons extends CommandBase {

    @Override
    public String getName() {
        return "bladeicons";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/bladeicons <status|auto on|off|build [all]|tune <scale|offx|offy> <值>|dump|clear>";
    }

    @Override
    public boolean checkPermission(MinecraftServer server, ICommandSender sender) {
        return true;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args) throws CommandException {
        String sub = args.length == 0 ? "status" : args[0].toLowerCase();

        if ("status".equals(sub)) {
            File dir = BladeIconBaker.dir();
            File[] files = dir.isDirectory() ? dir.listFiles() : new File[0];
            int cached = files == null ? 0 : files.length;
            reply(sender, "\u00a7e[BladeIcons]\n"
                    + "\u00a77  启用: \u00a7f" + BladeIconConfig.enabled + "\n"
                    + "\u00a77  自动补缺: \u00a7f" + BladeIconConfig.autoBake + "\n"
                    + "\u00a77  尺寸: \u00a7f" + BladeIconConfig.size
                    + "\u00a77  延迟: \u00a7f" + BladeIconConfig.bakeDelayMs + "ms\n"
                    + "\u00a77  已缓存: \u00a7f" + cached
                    + "\u00a77  排队: \u00a7f" + BladeIconBaker.pendingCount()
                    + "\u00a77  包裹物品: \u00a7f" + BladeItemRendererInstaller.wrappedCount() + "\n"
                    + "\u00a77  GUI 调用: \u00a7f" + BladeIconRenderer.guiCalls
                    + "\u00a77  实际绘制: \u00a7f" + BladeIconRenderer.iconDraws
                    + "\u00a77  加载失败: \u00a7f" + BladeIconRenderer.loadFails + "\n"
                    + "\u00a77  策略: \u00a7f" + BladeIconConfig.policy
                    + "\u00a77  JEI 列表命中: \u00a7f" + RenderContext.jeiListHits
                    + "\u00a77  创造/ JEI/ 旧行为: \u00a7f" + RenderContext.subCreative
                    + "/" + RenderContext.subJei + "/" + RenderContext.subAllGui
                    + "\u00a77  回退模型: \u00a7f" + RenderContext.fallback + "\n"
                    + "\u00a77  scale/off: \u00a7f" + BladeIconConfig.iconScale + " / "
                    + BladeIconConfig.iconOffsetX + " / " + BladeIconConfig.iconOffsetY
                    );
            return;
        }

        if ("auto".equals(sub)) {
            BladeIconConfig.autoBake = args.length >= 2 && "on".equalsIgnoreCase(args[1]);
            reply(sender, "\u00a7a[BladeIcons] 自动补缺: " + (BladeIconConfig.autoBake ? "开" : "关"));
            return;
        }

        if ("build".equals(sub)) {
            File dir = BladeIconBaker.dir();
            if (args.length >= 2 && "all".equalsIgnoreCase(args[1]) && dir.isDirectory()) {
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.getName().endsWith(".png")) {
                            f.delete();
                        }
                    }
                }
            }
            int queued = BladeItemRendererInstaller.enqueueAll();
            BladeIconConfig.autoBake = true;
            reply(sender, "\u00a7a[BladeIcons] 已排入 " + queued + " 张待烘焙（包裹物品 "
                    + BladeItemRendererInstaller.wrappedCount() + " 个，每帧 1 张，延迟 "
                    + BladeIconConfig.bakeDelayMs + "ms）");
            return;
        }

        if ("tune".equals(sub)) {
            if (args.length < 3) {
                reply(sender, "\u00a77[BladeIcons] 当前 scale=" + BladeIconConfig.iconScale
                        + " offx=" + BladeIconConfig.iconOffsetX
                        + " offy=" + BladeIconConfig.iconOffsetY
                        + "\n\u00a77用法: /bladeicons tune <scale|offx|offy> <数值>");
                return;
            }
            float v;
            try {
                v = Float.parseFloat(args[2]);
            } catch (NumberFormatException e) {
                reply(sender, "\u00a7c数值格式不对");
                return;
            }
            String what = args[1].toLowerCase();
            if ("scale".equals(what)) {
                BladeIconConfig.iconScale = Math.max(0.05F, Math.min(4.0F, v));
            } else if ("offx".equals(what)) {
                BladeIconConfig.iconOffsetX = v;
            } else if ("offy".equals(what)) {
                BladeIconConfig.iconOffsetY = v;
            } else {
                reply(sender, "\u00a7c只支持 scale / offx / offy");
                return;
            }
            reply(sender, "\u00a7a[BladeIcons] scale=" + BladeIconConfig.iconScale
                    + " offx=" + BladeIconConfig.iconOffsetX
                    + " offy=" + BladeIconConfig.iconOffsetY + "  \u00a77(回界面看效果)");
            return;
        }

        if ("dump".equals(sub)) {
            File out = new File(BladeIconBaker.dir().getParentFile(), "dump.tsv");
            int n = 0;
            try {
                File parent = out.getParentFile();
                if (parent != null && !parent.isDirectory()) {
                    parent.mkdirs();
                }
                PrintWriter w = new PrintWriter(out, "UTF-8");
                w.println("key\titem\tmeta\tmodel\ttexture\tdisplay");
                for (ItemStack stack : BladeItemRendererInstaller.collectAll()) {
                    String key = BladeIconRenderer.keyOf(stack);
                    if (key == null) {
                        continue;
                    }
                    net.minecraft.nbt.NBTTagCompound tag = stack.getTagCompound();
                    String model = tag == null ? "" : tag.getString("ModelName");
                    String texture = tag == null ? "" : tag.getString("TextureName");
                    String display = tag == null ? "" : tag.getString("CurrentItemName");
                    String id = stack.getItem().getRegistryName() == null ? "?"
                            : stack.getItem().getRegistryName().toString();
                    w.println(key + "\t" + id + "\t" + stack.getMetadata() + "\t"
                            + model + "\t" + texture + "\t" + display);
                    n++;
                }
                w.close();
                reply(sender, "\u00a7a[BladeIcons] 已导出 " + n + " 条：\u00a7f" + out.getAbsolutePath());
            } catch (Exception e) {
                reply(sender, "\u00a7c导出失败: " + e);
            }
            return;
        }

        if ("clear".equals(sub)) {
            File dir = BladeIconBaker.dir();
            int n = 0;
            if (dir.isDirectory()) {
                File[] files = dir.listFiles();
                if (files != null) {
                    for (File f : files) {
                        if (f.getName().endsWith(".png") && f.delete()) {
                            n++;
                        }
                    }
                }
            }
            BladeIconBaker.drainQueue();
            reply(sender, "\u00a77[BladeIcons] 已清空 " + n + " 张缓存");
            return;
        }

        reply(sender, "\u00a7c" + getUsage(sender));
    }

    private static void reply(ICommandSender sender, String text) {
        sender.sendMessage(new TextComponentString(text));
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args, BlockPos pos) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args,
                    "status", "auto", "build", "tune", "dump", "clear");
        }
        if (args.length == 2 && "auto".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "on", "off");
        }
        if (args.length == 2 && "build".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "all");
        }
        if (args.length == 2 && "tune".equalsIgnoreCase(args[0])) {
            return getListOfStringsMatchingLastWord(args, "scale", "offx", "offy");
        }
        return Collections.emptyList();
    }
}
