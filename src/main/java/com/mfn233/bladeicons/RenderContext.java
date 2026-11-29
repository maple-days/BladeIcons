package com.mfn233.bladeicons;

/**
 * 计数器（只用于 /bladeicons status）。
 */
public final class RenderContext {

    /** 判定为「JEI 物品列表在画」的次数 */
    public static int jeiListHits = 0;
    /** 因创造模式物品栏而替换 */
    public static int subCreative = 0;
    /** 因 JEI 列表而替换 */
    public static int subJei = 0;
    /** ALL_GUI 策略下替换 */
    public static int subAllGui = 0;
    /** 回退到 3D 模型 */
    public static int fallback = 0;

    private RenderContext() {
    }
}
