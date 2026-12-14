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
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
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
 * Platinum Based Treatment multiblock, ported from GTNotLeisure.
 * Structure definition kept verbatim; only base class, tooltip and a few GTNL-only hooks were replaced.
 */
public class PlatinumBasedTreatment extends MTEExtendedPowerMultiBlockBase<PlatinumBasedTreatment>
    implements ISurvivalConstructable {

    private static final String STRUCTURE_PIECE_MAIN = "main";

    private static final String MBS_PATH = "/assets/pbthub/multiblock/platinum_based_treatment.mbs";

    private static final String[][] shape = MbsStructureCodec.readResource(MBS_PATH);

    /** controller offset, structure is 17 x 18 x 15 */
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

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new PlatinumBasedTreatment(this.mName);
    }

    public HeatingCoilLevel getMCoilLevel() {
        return mCoilLevel;
    }

    public void setMCoilLevel(HeatingCoilLevel level) {
        mCoilLevel = level;
    }

    // ========================= structure =========================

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

        // original value is 30; relaxed to 26 because there are 56 hatch slots
        checkCasingMin(errors, mCountCasing, 26);

        // exactly 6 mufflers
        checkHatchExact(errors, HatchElement.Muffler, 6);
    }

    // ========================= processing =========================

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

    /** -5% EU per coil tier */
    private double euDiscount() {
        return 1.0D - getMCoilLevel().getTier() * 0.05D;
    }

    /** -5% duration per coil tier */
    private double durationModifier() {
        return 1.0D - getMCoilLevel().getTier() * 0.05D;
    }

    @Override
    public int getMaxParallelRecipes() {
        return GTUtility.getTier(this.getMaxInputVoltage()) * 4 + 8;
    }

    // ========================= tooltip =========================

    @Override
    public MultiblockTooltipBuilder createTooltip() {
        return new MultiblockTooltipBuilder().addMachineType("Platinum Based Treatment")
            .addInfo("Single-step separation and refining of platinum group metals")
            .addInfo("Each coil tier: -5% EU, -5% duration")
            .addInfo("Parallels = voltage tier x 4 + 8")
            .beginStructureBlock(15, 17, 18, false)
            .addController("Controller")
            .addCasingInfoRange("Multi-Use Casing", 26, 56, false)
            .addOtherStructurePart("Muffler Hatch", "exactly 6", 2)
            .addStructureInfo("Requires IV Solenoid Superconductor Coil")
            .toolTipFinisher();
    }

    // ========================= texture =========================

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
