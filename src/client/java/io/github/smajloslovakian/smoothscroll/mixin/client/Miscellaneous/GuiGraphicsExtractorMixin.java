package io.github.smajloslovakian.smoothscroll.mixin.client.Miscellaneous;

import java.util.Stack;

import org.joml.Vector2i;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import io.github.smajloslovakian.smoothscroll.duck.GuiGraphicsExtractorDuck;
import net.minecraft.client.gui.GuiGraphicsExtractor;

@Mixin(GuiGraphicsExtractor.class)
class GuiGraphicsExtractorMixin implements GuiGraphicsExtractorDuck {

    @Unique private Stack<Vector2i> pushedPositions = new Stack<>();

    @Override
    public void pushMousePos(int x, int y) {
        pushedPositions.add(new Vector2i(x, y));
    }

    @Override
    public void popMousePos() {
        pushedPositions.pop();
    }

    @WrapMethod(method = "mouseX")
    int pushedMouseX(Operation<Integer> operation) {
        return pushedPositions.isEmpty() ? operation.call() : pushedPositions.peek().x;
    }
    @WrapMethod(method = "mouseY")
    int pushedMouseY(Operation<Integer> operation) {
        return pushedPositions.isEmpty() ? operation.call() : pushedPositions.peek().y;
    }
    
}