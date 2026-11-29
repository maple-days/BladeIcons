package com.mfn233.bladeicons;

/**
 * 一帧内的渲染上下文。
 *
 * 由 {@link RenderContextHandler} 在 JEI 绘制前后翻转 {@link #inJei}，
 * 用事件优先级把 JEI/HEI 的绘制时段"括起来"，从而在它的面板里用图标、
 * 在别的界面里保留模型。
 */
public final class RenderContext {

    /** 当前是否处在 JEI/HEI 的绘制时段内 */
    public static boolean inJei = false;

    /** 诊断计数 */
    public static int jeiBrackets = 0;     // 进入括号的次数（每次 JEI 绘制 +1）
    public static int subCreative = 0;    // 因创造模式物品栏而替换
    public static int subJei = 0;         // 因 JEI 时段而替换
    public static int subAllGui = 0;      // ALL_GUI 策略下替换
    public static int fallback = 0;       // 回退到模型

    private RenderContext() {
    }

    public static void enter() {
        inJei = true;
        jeiBrackets++;
    }

    public static void exit() {
        inJei = false;
    }
}
