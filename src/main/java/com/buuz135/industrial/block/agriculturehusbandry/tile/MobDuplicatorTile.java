package com.buuz135.industrial.block.agriculturehusbandry.tile;

import com.buuz135.industrial.block.tile.IndustrialAreaWorkingTile;
import com.buuz135.industrial.block.tile.RangeManager;
import com.buuz135.industrial.capability.tile.BigEnergyHandler;
import com.buuz135.industrial.config.machine.agriculturehusbandry.MobDuplicatorConfig;
import com.buuz135.industrial.item.MobImprisonmentToolItem;
import com.buuz135.industrial.item.addon.RangeAddonItem;
import com.buuz135.industrial.module.ModuleAgricultureHusbandry;
import com.buuz135.industrial.module.ModuleTool;
import com.buuz135.industrial.utils.BlockUtils;
import com.buuz135.industrial.utils.FluidUtils;
import com.buuz135.industrial.utils.IndustrialTags;
import com.hrznstudio.titanium.annotation.Save;
import com.hrznstudio.titanium.component.energy.EnergyStorageComponent;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import com.hrznstudio.titanium.component.fluid.SidedFluidTankComponent;
import com.hrznstudio.titanium.component.inventory.SidedInventoryComponent;
import com.hrznstudio.titanium.item.AugmentWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import javax.annotation.Nonnull;
import java.util.List;
import java.util.UUID;

public class MobDuplicatorTile extends IndustrialAreaWorkingTile<MobDuplicatorTile> {

    private int maxProgress;
    private int powerPerOperation;
    private boolean exactCopy;

    @Save
    private SidedFluidTankComponent<MobDuplicatorTile> tank;

    @Save
    private SidedInventoryComponent<MobDuplicatorTile> input;

    public MobDuplicatorTile(BlockPos blockPos, BlockState blockState) {
        super(ModuleAgricultureHusbandry.MOB_DUPLICATOR, RangeManager.RangeType.TOP_UP, true, MobDuplicatorConfig.powerPerOperation, blockPos, blockState);
        this.addTank(tank = (SidedFluidTankComponent<MobDuplicatorTile>) new SidedFluidTankComponent<MobDuplicatorTile>("essence", MobDuplicatorConfig.tankSize, 43, 20, 0) {
                    @Override
                    public boolean isValid(int index, FluidResource resource) {
                        return resource.is(IndustrialTags.Fluids.EXPERIENCE);
                    }
                }
                .setColor(DyeColor.LIME)
                .setTankAction(FluidTankComponent.Action.FILL)
                .setComponentHarness(this)
        );

        this.addInventory(input = (SidedInventoryComponent<MobDuplicatorTile>) new SidedInventoryComponent<MobDuplicatorTile>("mob_imprisonment_tool", 64, 22, 1, 1)
                .setColor(DyeColor.ORANGE)
                .setInputFilter((itemStack, integer) -> itemStack.getItem().equals(ModuleTool.MOB_IMPRISONMENT_TOOL.get()))
                .setComponentHarness(this)
        );

        this.maxProgress = MobDuplicatorConfig.maxProgress;
        this.powerPerOperation = MobDuplicatorConfig.powerPerOperation;
        this.exactCopy = MobDuplicatorConfig.exactCopy;
    }

    @Override
    public WorkAction work() {

        if (input.getStackInSlot(0).isEmpty() || !hasEnergy(MobDuplicatorConfig.powerPerOperation))
            return new WorkAction(1, 0);
        if (tank.getFluid().isEmpty()) return new WorkAction(1, 0);

        ItemStack stack = input.getStackInSlot(0);
        LivingEntity entity = (LivingEntity) ((MobImprisonmentToolItem) stack.getItem()).getEntityFromStack(stack, this.level, MobDuplicatorConfig.exactCopy && exactCopy, true);
        if (entity == null) return new WorkAction(1, 0);

        List<? extends LivingEntity> entityAmount = level.getEntitiesOfClass(entity.getClass(), getWorkingArea().bounds());
        entityAmount.removeIf(entityLiving -> !entityLiving.isAlive());
        if (entityAmount.size() > 32) return new WorkAction(1, 0);

        int essenceNeeded = (int) (entity.getHealth() * MobDuplicatorConfig.essenceNeeded);
        int canSpawn = (int) ((tank.getFluid().isEmpty() ? 0 : tank.getFluid().getAmount()) / Math.max(essenceNeeded, 1));
        if (canSpawn == 0) return new WorkAction(1, 0);

        int spawnAmount = 1 + this.level.getRandom().nextInt(Math.min(canSpawn, 4));
        List<BlockPos> blocks = BlockUtils.getBlockPosInAABB(getWorkingArea().bounds());
        while (spawnAmount > 0) {
            if (tank.getFluid().getAmount() >= essenceNeeded) {
                entity = (LivingEntity) ((MobImprisonmentToolItem) stack.getItem()).getEntityFromStack(stack, this.level, MobDuplicatorConfig.exactCopy && exactCopy, true);
                int tries = 20;
                Vec3 random = blockPosToVec3d(blocks.get(this.level.getRandom().nextInt(blocks.size())));
                random = random.add(0.5, 0, 0.5);
                entity.snapTo(random.x, random.y, random.z, level.getRandom().nextFloat() * 360F, 0);
                entity.setUUID(UUID.randomUUID());
                if (entity instanceof Mob) {
                    ((Mob) entity).finalizeSpawn((ServerLevelAccessor) this.level, ((ServerLevelAccessor) this.level).getCurrentDifficultyAt(this.worldPosition), EntitySpawnReason.MOB_SUMMONED, null);
                }
                while (tries > 0 && !canEntitySpawn(entity)) {
                    random = blockPosToVec3d(blocks.get(this.level.getRandom().nextInt(blocks.size())));
                    random = random.add(0.5, 0, 0.5);
                    entity.snapTo(random.x, random.y, random.z, level.getRandom().nextFloat() * 360F, 0);
                    --tries;
                }
                if (tries <= 0) {
                    --spawnAmount;
                    continue;
                }

                this.level.addFreshEntity(entity);

                FluidUtils.extractForced(tank, essenceNeeded, false);
            }
            --spawnAmount;
        }
        if (canSpawn > 0) {
            return new WorkAction(1f, MobDuplicatorConfig.powerPerOperation);
        }

        return new WorkAction(1, 0);
    }

    private boolean canEntitySpawn(LivingEntity living) {
        return this.level.isUnobstructed(living) && (!this.level.containsAnyLiquid(living.getBoundingBox()));
    }

    private Vec3 blockPosToVec3d(BlockPos blockPos) {
        return new Vec3(blockPos.getX(), blockPos.getY(), blockPos.getZ());
    }

    @Override
    public VoxelShape getWorkingArea() {
        return new RangeManager(this.worldPosition, this.getFacingDirection(), RangeManager.RangeType.TOP_UP) {
            @Override
            public AABB getBox() {
                return super.getBox().expandTowards(0, 1, 0);
            }
        }.get(hasAugmentInstalled(RangeAddonItem.RANGE) ? ((int) AugmentWrapper.getType(getInstalledAugments(RangeAddonItem.RANGE).get(0), RangeAddonItem.RANGE) + 1) : 0);
    }

    @Nonnull
    @Override
    public MobDuplicatorTile getSelf() {
        return this;
    }

    @Nonnull
    @Override
    protected EnergyStorageComponent<MobDuplicatorTile> createEnergyStorage() {
        return new BigEnergyHandler<MobDuplicatorTile>(MobDuplicatorConfig.maxStoredPower, 10, 20) {
            @Override
            public void sync() {
                MobDuplicatorTile.this.syncObject(getEnergyStorage());
            }
        };
    }

    @Override
    public int getMaxProgress() {
        return MobDuplicatorConfig.maxProgress;
    }

    @Override
    public void saveSettings(Player player, CompoundTag tag) {
        tag.putBoolean("MC_exactCopy", exactCopy);
        super.saveSettings(player, tag);
    }

    @Override
    public void loadSettings(Player player, CompoundTag tag) {
        if (tag.contains("MC_exactCopy")) {
            exactCopy = tag.getBooleanOr("MC_exactCopy", false);
        }
        super.loadSettings(player, tag);
    }
}
