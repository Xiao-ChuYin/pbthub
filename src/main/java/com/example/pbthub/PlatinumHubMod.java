package com.example.pbthub;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;

/**
 * 铂处理综合枢纽 —— 从 GTNotLeisure 提取的单个多方块。
 * 源码来自 GTNotLeisure/GT-Not-Leisure（GPL-3.0）。
 */
@Mod(
    modid = PlatinumHubMod.MODID,
    name = "Platinum Hub",
    version = "1.0.0",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:gregtech;required-after:structurelib")
public class PlatinumHubMod {

    public static final String MODID = "pbthub";

    /** 机器注册 ID，请确保与你已装的 mod 不冲突 */
    private static final int MACHINE_ID = 32000;

    public static ItemStack PLATINUM_HUB;

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        // GT5U 的 MetaTileEntity 在构造函数里自行注册，这里只需要 new 出来
        PlatinumBasedTreatment machine = new PlatinumBasedTreatment(
            MACHINE_ID, "pbthub.platinum_based_treatment.machine", "Platinum Based Treatment");
        PLATINUM_HUB = machine.getStackForm(1);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        PlatinumBasedTreatmentRecipes.load();
    }
}
