package io.github.smajloslovakian.smoothscroll.mixin.client.CreativeScreen;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.ItemPickerMenu;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.inventory.Slot.Section;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import io.github.smajloslovakian.smoothscroll.Globals;
import io.github.smajloslovakian.smoothscroll.SmoothSc;
import io.github.smajloslovakian.smoothscroll.cfg.SmScCfg;
import io.github.smajloslovakian.smoothscroll.duck.CreativeModeInventoryScreenDuck;
import io.github.smajloslovakian.smoothscroll.duck.GuiGraphicsExtractorDuck;

// TODO check compatibility with: item borders, flow

@Mixin(value = CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<ItemPickerMenu> implements CreativeModeInventoryScreenDuck {

    @Unique private boolean mouseInBounds = true;
    @Unique private int slotSize = 18;
    @Unique private int rowOffset = 0; // this offsets, from which row to pull items from and populate slots, it also counter-affects drawoffset
    @Unique private float smoothScrollOffs = 0; // counted in proportion
    @Shadow float scrollOffs; // this is the target
    @Shadow static CreativeModeTab selectedTab;
    @Shadow private static @Final SimpleContainer CONTAINER;

    @WrapOperation(method = "extractBackground", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blit(Lnet/minecraft/client/gui/GuiPipeline;Lnet/minecraft/resources/Identifier;IIFFIIII)V"))
    private void drawBackgroundWrap(GuiGraphicsExtractor graphics, GuiPipeline renderPipeline, Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth, int textureHeight, Operation<Void> operation) {
        
        if (!isSelectedTabScrollable()) {
            operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            return;
        }

        var ix = x + 8;
        var iy = y + 17;
        var iu = u + 8;
        var iv = v + 17;
        var iwidth = 162;
        var iheight = 90;/* */

        // transparent background compatibility
        // up, down, left, right
        graphics.enableScissor(-10000, -10000, 10000, iy + 1);
        operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
        graphics.disableScissor();
        graphics.enableScissor(-10000, iy + iheight - 1, 10000, 10000);
        operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
        graphics.disableScissor();
        graphics.enableScissor(-10000, iy + 1, ix, iy + iheight - 1);
        operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
        graphics.disableScissor();
        graphics.enableScissor(ix + iwidth, iy + 1, 10000, iy + iheight - 1);
        operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
        graphics.disableScissor();

        if (FabricLoader.getInstance().getObjectShare().get("flow:is_caching_screen") instanceof Boolean isCaching && isCaching)
            return;

        // test item count in tabs
        /*while (menu.items.size() > 45) {
            SmoothSc.print("LALLALALA");
            menu.items.remove(0);
        }/* */

        //SmoothSc.print(scrollOffs);
        smoothScrollOffs = (smoothScrollOffs - scrollOffs) * (float) Math.pow(SmScCfg.creativeScreenSmoothness, SmoothSc.getLastFrameDuration()) + scrollOffs;

        float rowCount = calculateRowCount();
        float menuScrollOffset = 0;
        if (rowCount != 0) {
            if (graphics.mouseY() - y > 60 && smoothScrollOffs != 0) {
                rowOffset = 1;
            }
            else {
                rowOffset = 0;
            }
            menuScrollOffset = rowOffset / rowCount;
        }
        // no effect because of later scroll usage
        //menu.scrollTo(smoothScrollOffs + menuScrollOffset);
        
        // background rendering
        //graphics.fill(x, y, x+1, y+1, ARGB.color(255, 0, 255, 255));
        //graphics.fill(xm, ym, xm+1, ym+1, ARGB.color(255, 255, 0, 255));
        //graphics.setTooltipForNextFrame(Component.literal(xm - x + ", " + (ym - y)), xm, ym);
        // xy 142, 63
        // ixiy 150, 80
        // ixxiyy 311, 169

        mouseInBounds = graphics.mouseX() >= ix && graphics.mouseX() < ix + iwidth && graphics.mouseY() >= iy && graphics.mouseY() < iy + iheight;

        var yOffset = -(scrollOffsToPixels(smoothScrollOffs) % (slotSize * 5));

        //graphics.fill(x, y, x+1000, y+1000, ARGB.color(50, 0, 255, 255));

        graphics.enableScissor(ix, iy + 1, ix + iwidth, iy + iheight - 1);

        graphics.pose().pushMatrix();
        //graphics.pose().translate(8, 17);
        graphics.pose().translate(0, yOffset);

        if (SmScCfg.creativeUseScissorTexture) {
            graphics.enableScissor(ix, iy, ix + iwidth, iy + iheight + 1);
            operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            graphics.disableScissor();

            graphics.pose().translate(0, slotSize * 5);

            graphics.enableScissor(ix, iy + 1, ix + iwidth, iy + iheight);
            operation.call(graphics, renderPipeline, texture, x, y, u, v, width, height, textureWidth, textureHeight);
            graphics.disableScissor();
        } else {
            operation.call(graphics, renderPipeline, texture, ix, iy, iu, iv, iwidth, iheight, textureWidth, textureHeight);

            graphics.pose().translate(0, slotSize * 5);

            operation.call(graphics, renderPipeline, texture, ix, iy, iu, iv, iwidth, iheight, textureWidth, textureHeight);
        }
        graphics.pose().popMatrix();

        graphics.pose().pushMatrix();
        graphics.pose().translate(0, getDrawOffset());

        menu.scrollTo(smoothScrollOffs + 1 / rowCount * (rowOffset == 0 ? 5 : 0));
        // the first row of items is now consisting of the fake items to render

        for (int i = 0; i < 9; i++) {
            var tempSlotWidget = new SlotWidget(menu.slots.get(i), minecraft, 0, x, y + 5 * slotSize - rowOffset * 6 * slotSize, null);
            tempSlotWidget.active = false;
            tempSlotWidget.extractRenderState(graphics);
        }

        graphics.pose().popMatrix();
        //graphics.fill(x, y, x+1000, y+1000, ARGB.color(50, 255, 255, 0));
        graphics.disableScissor();

        menu.scrollTo(smoothScrollOffs + menuScrollOffset);
    }

    @Unique private boolean superScrolled = false;
    @WrapOperation(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;mouseScrolled(DDDD)Z"))
    private boolean superMouseScrolledWrap(@Coerce Object instance, double x, double y, double scrollX, double scrollY, Operation<Boolean> original) {
        superScrolled = original.call(instance, x, y, scrollX, scrollY);
        return superScrolled;
    }

    @WrapMethod(method = "mouseScrolled")
    private boolean mouseScrolledWrap(double x, double y, double scrollX, double scrollY, Operation<Boolean> operation) {
        //SmoothSc.print(scrollY);
        var prevScroll = scrollOffs;
        var ret = operation.call(x, y, scrollX, scrollY);
        
        // if unscrollable or item (ex. bundle) scrolled
        if (!ret || superScrolled) {
            return ret;
        }


        var pixelscroll = scrollOffsToPixels(prevScroll);
        pixelscroll -= SmScCfg.creativeScreenAmount * scrollY;
        scrollOffs = Math.clamp(pixelsToScrollOffs(pixelscroll), 0, 1);
        if (Globals.touchpadScrolledY) {
            smoothScrollOffs = scrollOffs;
        }
        

        return ret;
    }
    @Override
    public void extractContents(final GuiGraphicsExtractor graphics) {
        var offset = mouseInBounds ? - Math.round(getDrawOffset()) : 0;
        var gDuck = (GuiGraphicsExtractorDuck) graphics;
        gDuck.pushMousePos(graphics.mouseX(), graphics.mouseY() + offset);
        super.extractContents(graphics);
        gDuck.popMousePos();
    }
    @WrapMethod(method = "mouseClicked")
    public boolean mouseClickedWrap(MouseButtonEvent event, boolean doubleClick, Operation<Boolean> operation) {
        var offset = mouseInBounds ? - Math.round(getDrawOffset()) : 0;
        return operation.call(new MouseButtonEvent(event.x(), event.y() + offset, event.buttonInfo()), doubleClick);
    }
    @WrapMethod(method = "mouseReleased")
    public boolean mouseReleasedWrap(MouseButtonEvent event, Operation<Boolean> operation) {
        var offset = mouseInBounds ? - Math.round(getDrawOffset()) : 0;
        return operation.call(new MouseButtonEvent(event.x(), event.y() + offset, event.buttonInfo()));
    }
    @WrapMethod(method = "selectTab")
    public void selectTabWrap(CreativeModeTab tab, Operation<Void> operation) {
        smoothScrollOffs = 0;
        operation.call(tab);
    }
    



    //@WrapOperation(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen/ItemPickerMenu;scrollTo(F)V"))
    //private void dontScrollTo(ItemPickerMenu itemPickerMenu, float scrollOffs, Operation<Void> operation) {}

    @Override
    @Unique
    public float getDrawOffset() {
        if (!selectedTab.canScroll()) {
            return 0;
        }
        return -scrollOffsToPixels(smoothScrollOffs) % slotSize + slotSize * rowOffset;
    }
    @Unique
    private float scrollOffsToPixels(float scrollOffs) {
        return scrollOffs * calculateRowCount() * slotSize;
    }
    @Unique
    private float pixelsToScrollOffs(float pixels) {
        return pixels / slotSize / calculateRowCount();
    }
    @Unique
    private int calculateRowCount() {
        return ((ItemPickerMenuAccessor)menu).getCalculatedRowCount();
    }
    @Override
    public void enMask(GuiGraphicsExtractor graphics) {
        //graphics.enableScissor(8, 18, 170, 106);
        graphics.enableScissor(graphics.guiWidth() / 2 - 90, graphics.guiHeight() / 2 - 50, graphics.guiWidth() / 2 + 72, graphics.guiHeight() / 2 + 38);
        graphics.pose().pushMatrix();
        graphics.pose().translate(0, getDrawOffset());
    }
    @Override
    public void deMask(GuiGraphicsExtractor graphics) {
        graphics.pose().popMatrix();

        if (SmScCfg.enableMaskDebug) {
            graphics.fill(0, 0, 10000, 10000, ARGB.color(50, 255, 0, 255));
        }
        graphics.disableScissor();
        if (SmScCfg.enableMaskDebug) {
            SmoothSc.debugTextDraw(graphics, "" + graphics.mouseX() + ", " + graphics.mouseY(), graphics.mouseX(), graphics.mouseY());
        }
    }
    @Override
    public boolean isMouseInbounds() {
        return mouseInBounds;
    }
    @Override
    public boolean isSelectedTabScrollable() {
        return selectedTab.canScroll();
    }

    public CreativeModeInventoryScreenMixin(ItemPickerMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
}
