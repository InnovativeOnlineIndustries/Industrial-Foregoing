package com.buuz135.industrial.item.infinity;

import com.buuz135.industrial.gui.component.ItemStackTankScreenAddon;
import com.buuz135.industrial.utils.IFAttachments;
import com.hrznstudio.titanium.api.IFactory;
import com.hrznstudio.titanium.api.client.IScreenAddonProvider;
import com.hrznstudio.titanium.component.fluid.FluidTankComponent;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ItemAccessResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class InfinityTankStorage extends ItemAccessResourceHandler<FluidResource> implements IScreenAddonProvider {

    private final List<TankDefinition> tanks;

    public InfinityTankStorage(ItemAccess access, TankDefinition... tanks) {
        super(access, tanks.length);
        this.tanks = List.of(tanks);
    }

    private FluidStack contents(ItemResource item, int index) {
        var tag = item.get(IFAttachments.INFINITY_TANKS.get());
        if (tag == null || !tag.contains(tanks.get(index).name())) return FluidStack.EMPTY;
        var ops = IFAttachments.registryAccess().createSerializationContext(NbtOps.INSTANCE);
        return tag.read(tanks.get(index).name(), FluidStack.OPTIONAL_CODEC, ops).orElse(FluidStack.EMPTY);
    }

    @Override
    protected FluidResource getResourceFrom(ItemResource item, int index) {
        return FluidResource.of(contents(item, index));
    }

    @Override
    protected int getAmountFrom(ItemResource item, int index) {
        return contents(item, index).getAmount();
    }

    @Override
    protected ItemResource update(ItemResource item, int index, FluidResource resource, int amount) {
        var saved = item.get(IFAttachments.INFINITY_TANKS.get());
        var tag = saved == null ? new CompoundTag() : saved.copy();
        tag.store(tanks.get(index).name(), FluidStack.OPTIONAL_CODEC,
                IFAttachments.registryAccess().createSerializationContext(NbtOps.INSTANCE), resource.toStack(amount));
        return item.with(IFAttachments.INFINITY_TANKS.get(), tag);
    }

    @Override
    public boolean isValid(int index, FluidResource resource) {
        return resource.test(tanks.get(index).filter());
    }

    @Override
    protected int getCapacity(int index, FluidResource resource) {
        return tanks.get(index).capacity();
    }

    @Override
    public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return tanks.get(index).insert() ? super.insert(index, resource, amount, transaction) : 0;
    }

    @Override
    public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
        return tanks.get(index).extract() ? super.extract(index, resource, amount, transaction) : 0;
    }

    @Override
    public List<IFactory<?>> getScreenAddons() {
        List<IFactory<?>> addons = new ArrayList<>();
        for (int i = 0; i < tanks.size(); i++) {
            TankDefinition tank = tanks.get(i);
            int index = i;
            addons.add(() -> new ItemStackTankScreenAddon(tank.x(), tank.y(), this, index, tank.type(), tank.definedFluidStack()));
        }
        return addons;
    }

    public record TankDefinition(String name, int capacity, int x, int y, Predicate<FluidStack> filter, boolean extract,
                                 boolean insert, FluidTankComponent.Type type, FluidStack definedFluidStack) {
    }
}
