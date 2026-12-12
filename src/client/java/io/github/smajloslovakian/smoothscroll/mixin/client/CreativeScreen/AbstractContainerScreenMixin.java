package io.github.smajloslovakian.smoothscroll.mixin.client.CreativeScreen;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import io.github.smajloslovakian.smoothscroll.SmoothSc;
import io.github.smajloslovakian.smoothscroll.duck.CreativeModeInventoryScreenDuck;
import io.github.smajloslovakian.smoothscroll.duck.GuiGraphicsExtractorDuck;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;

@Mixin(AbstractContainerScreen.class)
public class AbstractContainerScreenMixin {
    @Unique private int slotGroupIndex;

    @Inject(method = "extractSlots", at = @At("HEAD"))
    void extractSlotsHead(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        slotGroupIndex = 0;
    }

    @WrapOperation(method = "extractSlots", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/inventory/SlotGroup;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
    void extractSlotgroupRenderState(SlotGroup group, GuiGraphicsExtractor graphics, Operation<Void> operation) {
        if (this instanceof CreativeModeInventoryScreenDuck a && a.isSelectedTabScrollable() && slotGroupIndex++ == 0) {
            a.enMask(graphics);
            operation.call(group, graphics);
            a.deMask(graphics);
        } else {
            operation.call(group, graphics);
        }
    }
    // thanks mojank, couldn't you make this even more of a pain?
    @ModifyVariable(method = "getHoveredSlot", at = @At("STORE"), ordinal = 1)
    private double mouseY(double my) {
        if (this instanceof CreativeModeInventoryScreenDuck a && a.isSelectedTabScrollable()) {
            var offset = a.isMouseInbounds() ? - Math.round(a.getDrawOffset()) : 0;
            return my + offset;
        }
        return my;
    }
}
