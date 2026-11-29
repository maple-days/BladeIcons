package com.mfn233.bladeicons;

import net.minecraftforge.client.event.GuiContainerEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * 用事件优先级把 JEI/HEI 的绘制包起来。
 *
 * HEI 的面板画在 GuiScreenEvent.DrawScreenEvent.Post（和 GuiContainerEvent.DrawForeground）
 * 里，用的是默认优先级。Forge 同一事件按 HIGHEST → … → LOWEST 执行，
 * 所以我们在 HIGHEST 进入、在 LOWEST 退出，中间正好是它的绘制窗口。
 *
 * 没有 Mixin，也不依赖 JEI 的 API。
 */
public final class RenderContextHandler {

    private RenderContextHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onDrawScreenPostEnter(GuiScreenEvent.DrawScreenEvent.Post event) {
        RenderContext.enter();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDrawScreenPostExit(GuiScreenEvent.DrawScreenEvent.Post event) {
        RenderContext.exit();
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onContainerForegroundEnter(GuiContainerEvent.DrawForeground event) {
        RenderContext.enter();
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onContainerForegroundExit(GuiContainerEvent.DrawForeground event) {
        RenderContext.exit();
    }
}
