package com.mfn233.bladeicons;

import net.minecraftforge.common.config.Configuration;

import java.io.File;

public final class BladeIconConfig {

    public static boolean enabled = true;
    /** 自动补缺：发现没有图标的刀就排进队列 */
    public static boolean autoBake = true;
    public static int size = 128;
    /** 替换策略：CREATIVE_AND_JEI（默认）/ CREATIVE_ONLY / ALL_GUI */
    public static String policy = "CREATIVE_AND_JEI";
    /** 破损的刀是否强制用模型 */
    public static boolean skipDamaged = false;
    public static boolean debug = false;

    /** 注册名路径里包含这些词就不当作刀（刀魂、材料等）；可在配置里改 */
    public static String[] blacklist = {
            "proudsoul", "fpn_core", "ofuda", "fluorite", "sphere", "ingot", "crystal", "bladesoul"
    };

    /** 图标相对槽位的缩放（1.0 = 贴图边长对应 1.5 个槽位） */
    public static float iconScale = 1.0F;
    /** 图标偏移，单位是槽位 */
    public static float iconOffsetX = 0.5F;
    public static float iconOffsetY = 0.5F;
    /** 入队后等待多久再烘焙（毫秒），让模型与贴图加载完成 */
    public static int bakeDelayMs = 8000;
    /** 烘完多久再核验一次（毫秒）；结果不同就用新的覆盖 */
    public static int verifyDelayMs = 12000;

    private BladeIconConfig() {
    }

    public static String[] getBlacklist() {
        return blacklist == null ? new String[0] : blacklist;
    }

    public static void load(File file) {
        Configuration cfg = new Configuration(file);
        cfg.load();

        enabled = cfg.getBoolean("enabled", "general", true,
                "是否在物品界面用烘焙图标替代 3D 模型");
        autoBake = cfg.getBoolean("autoBake", "general", true,
                "自动补缺：缺少图标的刀会被排队烘焙（每帧 1 张）");
        policy = cfg.getString("policy", "general", "CREATIVE_AND_JEI",
                "替换策略：CREATIVE_AND_JEI = 只在创造物品栏与 JEI 用图标；"
                        + "CREATIVE_ONLY = 仅创造物品栏；ALL_GUI = 任何界面（旧行为）",
                new String[]{"CREATIVE_AND_JEI", "CREATIVE_ONLY", "ALL_GUI"});
        skipDamaged = cfg.getBoolean("skipDamaged", "general", false,
                "破损的刀（耐久不满）是否强制显示模型");
        size = cfg.getInt("size", "general", 128, 32, 512,
                "图标边长（像素）；需要重新烘焙才生效");
        debug = cfg.getBoolean("debug", "general", false,
                "在日志里输出烘焙细节");
        blacklist = cfg.getStringList("blacklist", "general",
                new String[]{"proudsoul", "fpn_core", "ofuda", "fluorite",
                        "sphere", "ingot", "crystal", "bladesoul"},
                "注册名路径里包含这些词的物品不当作刀（刀魂、材料等）。"
                        + "不要排除 wrapper，那是包装状态的刀。");

        iconScale = cfg.getFloat("iconScale", "tuning", 1.0F, 0.05F, 4.0F,
                "图标相对槽位的缩放；可用 /bladeicons tune scale 热调");
        iconOffsetX = cfg.getFloat("iconOffsetX", "tuning", 0.5F, -4.0F, 4.0F,
                "图标横向偏移（槽位单位）；可用 /bladeicons tune offx 热调");
        iconOffsetY = cfg.getFloat("iconOffsetY", "tuning", 0.5F, -4.0F, 4.0F,
                "图标纵向偏移（槽位单位）；可用 /bladeicons tune offy 热调");
        bakeDelayMs = cfg.getInt("bakeDelayMs", "tuning", 8000, 0, 60000,
                "入队后等待多少毫秒再烘焙，让模型和贴图先加载完");
        verifyDelayMs = cfg.getInt("verifyDelayMs", "tuning", 12000, 0, 120000,
                "烘完多久再核验一次；结果不同则用新的覆盖");

        if (cfg.hasChanged()) {
            cfg.save();
        }
    }
}
