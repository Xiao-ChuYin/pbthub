package com.example.pbthub;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnewhorizon.structurelib.structure.StructureUtility;

import com.example.pbthub.util.MbsStructureCodec;

import gregtech.api.casing.Casings;
import gregtech.api.enums.HatchElement;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.Textures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTStructureUtility;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.ParallelHelper;
import gregtech.common.misc.GTStructureChannels;

/**
 * 铂处理综合枢纽（Platinum Based Treatment）。
 *
 * 移植自 GTNotLeisure 的同名多方块，结构定义逐字保留，仅做了以下改动：
 * 1. 基类由 GTNL 的 MultiMachineBase 换成 GT 原生的 MTEExtendedPowerMultiBlockBase；
 * 2. 提示框由 GTNLMultiblockTooltipBuilder 换成 GT 原生 MultiblockTooltipBuilder；
 * 3. 外壳贴图 ID 从 getCasingTextureID() 改为 Casings.MultiUseCasing.getTextureId()；
 * 4. 去掉 GTNL 专有的 setupParameters() / getRecipeCatalystPriority() / getTexture()。
 */
public class PlatinumBasedTreatment extends MTEExtendedPowerMultiBlockBase<PlatinumBasedTreatment>
    implements ISurvivalConstructable {

    private static final String STRUCTURE_PIECE_MAIN = "main";

    /** 结构文件路径：src/main/resources/assets/<你的modid>/multiblock/platinum_based_treatment.mbs */
    private static final String MBS_PATH = "/assets/pbthub/multiblock/platinum_based_treatment.mbs";

    private static final String[][] shape = MbsStructureCodec.readResource(MBS_PATH);

    /** 控制器相对位置（与原始代码一致），结构真实尺寸为 17 x 18 x 15 */
    private static final int HORIZONTAL_OFF_SET = 7;
    private static final int VERTICAL_OFF_SET = 15;
    private static final int DEPTH_OFF_SET = 0;

    private HeatingCoilLevel mCoilLevel = HeatingCoilLevel.None;
    private int mCountCasing = -1;
    private int mGlassTier = -1;

    public PlatinumBasedTreatment(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    public PlatinumBasedTreatment(String aName) {
        super(aName);
    }

    public HeatingCoilLevel getMCoilLevel() {
        return mCoilLevel;
    }

    public void setMCoilLevel(HeatingCoilLevel level) {
        mCoilLevel = level;
    }

    // ========================= 结构定义 =========================

    @Override
    public IStructureDefinition<PlatinumBasedTreatment> getStructureDefinition() {
        return StructureDefinition.<PlatinumBasedTreatment>builder()
            .addShape(STRUCTURE_PIECE_MAIN, StructureUtility.transpose(shape))
            .addElement(
                'A',
                GTStructureUtility.chainAllGlasses(-1, (te, tier) -> te.mGlassTier = tier, te -> te.mGlassTier))
            .addElement('B', Casings.HeatProofMachineCasing.asElement())
            .addElement('C', Casings.IVSolenoidSuperconductorCoil.asElement())
            .addElement('D', Casings.SolidifierCasing.asElement())
            .addElement('E', Casings.SolidifierRadiator.asElement())
            .addElement('F', Casings.RobustTungstenSteelMachineCasing.asElement())
            .addElement('G', Casings.CleanStainlessSteelMachineCasing.asElement())
            .addElement(
                'H',
                GTStructureChannels.HEATING_COIL.use(
                    GTStructureUtility.activeCoils(
                        GTStructureUtility.ofCoil(
                            PlatinumBasedTreatment::setMCoilLevel,
                            PlatinumBasedTreatment::getMCoilLevel))))
            .addElement('I', Casings.ChemicallyInertMachineCasing.asElement())
            .addElement('J', Casings.PTFEPipeCasing.asElement())
            .addElement('K', GTStructureUtility.ofFrame(gregtech.api.enums.Materials.BlackSteel))
            .addElement('L', Casings.IndustrialSieveCasing.asElement())
            .addElement('M', Casings.LargeSieveGrate.asElement())
            .addElement('N', Casings.ThermalContainmentCasing.asElement())
            .addElement(
                'O',
                GTStructureUtility.buildHatchAdder(PlatinumBasedTreatment.class)
                    .casingIndex(Casings.MultiUseCasing.getTextureId())
                    .hint(1)
                    .atLeast(
                        HatchElement.InputHatch,
                        HatchElement.InputBus,
                        HatchElement.OutputHatch,
                        HatchElement.OutputBus,
                        HatchElement.Maintenance,
                        HatchElement.Energy.or(HatchElement.ExoticEnergy))
                    .buildAndChain(
                        StructureUtility.onElementPass(x -> ++x.mCountCasing, Casings.MultiUseCasing.asElement())))
            .addElement('P', Casings.CentrifugeCasing.asElement())
            .addElement('Q', Casings.ElectrolyzerCasing.asElement())
            .addElement('R', HatchElement.Muffler.newAny(Casings.HeatProofMachineCasing.getTextureId(), 6))
            .build();
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, HORIZONTAL_OFF_SET, VERTICAL_OFF_SET, DEPTH_OFF_SET);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            HORIZONTAL_OFF_SET,
            VERTICAL_OFF_SET,
            DEPTH_OFF_SET,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mCountCasing = 0;
        if (!checkPiece(STRUCTURE_PIECE_MAIN, HORIZONTAL_OFF_SET, VERTICAL_OFF_SET, DEPTH_OFF_SET, errors)) return;

        // 原始值是 30。这里放宽到 26：O 位共 56 个，留够输入/输出/维护/能源的位置。
        checkCasingMin(errors, mCountCasing, 26);

        // 消声仓必须恰好 6 个（GT 原生方法）
        checkHatchExact(errors, HatchElement.Muffler, 6);
    }

    // ========================= 运行逻辑 =========================

    @Override
    protected ProcessingLogic createProcessingLogic() {
        ProcessingLogic logic = new ProcessingLogic() {

            @Override
            protected double calculateDuration(GTRecipe recipe, ParallelHelper helper, OverclockCalculator calculator) {
                return super.calculateDuration(recipe, helper, calculator) * durationModifier();
            }
        };
        logic.setEuModifier(euDiscount());
        logic.setMaxParallelSupplier(this::getMaxParallelRecipes);
        return logic;
    }

    /** 线圈每升一级：EU -5% */
    private double euDiscount() {
        return 1.0D - getMCoilLevel().getTier() * 0.05D;
    }

    /** 线圈每升一级：时长 -5% */
    private double durationModifier() {
        return 1.0D - getMCoilLevel().getTier() * 0.05D;
    }

    @Override
    public int getMaxParallelRecipes() {
        return GTUtility.getTier(this.getMaxInputVoltage()) * 4 + 8;
    }

    // ========================= 提示框 =========================

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        return new MultiblockTooltipBuilder().addMachineType("Platinum Based Treatment")
            .addInfo("单步完成铂族金属的分离与提纯")
            .addInfo("线圈等级每提升一级：耗电 -5%，耗时 -5%")
            .addInfo("并行数 = 当前电压等级 x 4 + 8")
            .beginStructureBlock(15, 17, 18, false)
            .addController("控制器")
            .addCasingInfoRange("多用途外壳 / 仓室", 26, 56, false)
            .addOtherStructurePart("消声仓", "恰好 6 个", 2)
            .addStructureInfo("必须使用 IV 超导线圈方块")
            .toolTipFinisher();
    }

    // ========================= 贴图 =========================

    @Override
    public ITexture[] getTexture(IGregTechTileEntity baseMetaTileEntity, ForgeDirection side, ForgeDirection facing,
        int colorIndex, boolean active, boolean redstone) {
        if (side == facing) {
            if (active) {
                return new ITexture[] {
                    Textures.BlockIcons.getCasingTextureForId(Casings.HeatProofMachineCasing.getTextureId()),
                    TextureFactory.builder()
                        .addIcon(Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE)
                        .extFacing()
                        .build(),
                    TextureFactory.builder()
                        .addIcon(Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE_GLOW)
                        .extFacing()
                        .glow()
                        .build() };
            }
            return new ITexture[] {
                Textures.BlockIcons.getCasingTextureForId(Casings.HeatProofMachineCasing.getTextureId()),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE)
                    .extFacing()
                    .build(),
                TextureFactory.builder()
                    .addIcon(Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] {
            Textures.BlockIcons.getCasingTextureForId(Casings.HeatProofMachineCasing.getTextureId()) };
    }
}
