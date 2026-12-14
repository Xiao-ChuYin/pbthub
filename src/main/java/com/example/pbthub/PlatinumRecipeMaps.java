package com.example.pbthub;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMapBackend;
import gregtech.api.recipe.RecipeMapBuilder;
import gregtech.api.util.GTOreDictUnificator;

/**
 * 铂处理综合枢纽的配方表。
 *
 * 对应原 GTNL 的 GTNLRecipeMaps.PlatinumBasedTreatmentRecipes。
 * 注意：原版用了 .frontend(GeneralFrontend::new)，但本地 GT5U 5.09.54.277 里没有
 * GeneralFrontend 这个类（它在 GTNLLib 里），所以这里用默认前端。
 * 如果你确实想要那个前端，可以自己实现一个 RecipeMapFrontend 再挂上去。
 */
public final class PlatinumRecipeMaps {

    private PlatinumRecipeMaps() {}

    /** 8 物品进 / 12 物品出 / 4 流体进 / 4 流体出 —— 与原始定义一致 */
    public static final RecipeMap<RecipeMapBackend> PLATINUM_BASED_TREATMENT = RecipeMapBuilder
        .of("pbthub.recipe.platinum_based_treatment")
        .maxIO(8, 12, 4, 4)
        .progressBar(GTUITextures.PROGRESSBAR_ARROW_MULTIPLE)
        .build();

    /** 供 NEI 显示用的代表物品（原版用的是机器本体，这里用铂粉） */
    public static Object displayStack() {
        return GTOreDictUnificator.get(OrePrefixes.dust, Materials.Platinum, 1);
    }
}
