package jp.main.taikun.insaneae.client;

import appeng.client.gui.Icon;
import appeng.client.gui.style.Blitter;
import appeng.client.gui.widgets.IconButton;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
//? if <1.21 {
/*import com.mojang.blaze3d.systems.RenderSystem;
*///?}

/**
 * AE2 のツールバーのボタンに、AE2 の {@link Icon} ではなく自前の 16x16 の絵を載せたもの。
 *
 * <p>背景は AE2 に描かせ、絵だけを後から重ねる。AE2 の {@code IconButton} は版で描き方が違うので、
 * 絵の位置もそれに合わせている。</p>
 */
public class TexturedIconButton extends IconButton {

    private final Blitter sprite;

    public TexturedIconButton(ResourceLocation texture, Component message, Button.OnPress onPress) {
        super(onPress);
        this.sprite = Blitter.texture(texture, 16, 16).src(0, 0, 16, 16);
        setMessage(message);
    }

    @Override
    protected Icon getIcon() {
        //? if >=1.21 {
        // 1.21.1 の IconButton はアイコンが null なら背景だけを描く
        return null;
        //?} else {
        /*// 1.20.1 の IconButton は null を受け付けない。背景と同じ絵を同じ位置に重ねさせて、見た目を変えない
        return Icon.TOOLBAR_BUTTON_BACKGROUND;
        *///?}
    }

    @Override
    public void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderWidget(graphics, mouseX, mouseY, partialTick);
        if (!visible) {
            return;
        }
        //? if >=1.21 {
        // AE2 1.21.1 はマウスが乗ると絵を 1px 下げる
        sprite.copy().dest(getX(), getY() + 1 + (isHovered() ? 1 : 0)).zOffset(3).blit(graphics);
        //?} else {
        /*// AE2 1.20.1 の IconButton がアイコンを描くときと同じ描画状態にそろえる
        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        sprite.copy().dest(getX(), getY()).blit(graphics);
        RenderSystem.enableDepthTest();
        *///?}
    }
}
