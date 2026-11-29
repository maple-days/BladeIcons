package com.mfn233.bladeicons;

import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(modid = Tags.MOD_ID, name = Tags.MOD_NAME, version = Tags.VERSION,
        clientSideOnly = true, dependencies = "required-after:flammpfeil.slashblade")
public class BladeIcons {

    public static final Logger LOGGER = LogManager.getLogger(Tags.MOD_NAME);

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        BladeIconConfig.load(event.getSuggestedConfigurationFile());
        LOGGER.info("BladeIcons loaded: enabled={} autoBake={} size={}",
                BladeIconConfig.enabled, BladeIconConfig.autoBake, BladeIconConfig.size);
    }

    @SideOnly(Side.CLIENT)
    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        ClientCommandHandler.instance.registerCommand(new CommandBladeIcons());
        BladeItemRendererInstaller.install();
        MinecraftForge.EVENT_BUS.register(BladeIconBaker.class);
        MinecraftForge.EVENT_BUS.register(RenderContextHandler.class);
    }
}