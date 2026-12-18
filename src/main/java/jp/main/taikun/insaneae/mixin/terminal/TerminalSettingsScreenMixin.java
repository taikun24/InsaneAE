package jp.main.taikun.insaneae.mixin.terminal;

import appeng.client.gui.AESubScreen;
import appeng.client.gui.me.common.MEStorageScreen;
import appeng.client.gui.me.common.TerminalSettingsScreen;
import appeng.client.gui.style.BackgroundGenerator;
import appeng.client.gui.style.GeneratedBackground;
import appeng.client.gui.style.PaletteColor;
import appeng.client.gui.widgets.AECheckbox;
import appeng.menu.me.common.MEStorageMenu;
import jp.main.taikun.insaneae.config.InsaneAEClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * AE2のターミナル設定の画面の下に、InsaneAEの項目を足す。
 *
 * <p>AE2の画面は部品の位置をスタイルJSONから引くが、JSONを上書きすると、同じJSONを上書きする
 * 他のアドオンとどちらか一方しか効かない。そこでJSONには触らず、画面を下に伸ばして
 * 部品をコードで置く。</p>
 */
@Mixin(value = TerminalSettingsScreen.class, remap = false)
public abstract class TerminalSettingsScreenMixin<C extends MEStorageMenu> extends AESubScreen<C, MEStorageScreen<C>> {

    /** AE2の画面の下端 (JSONの高さ) から、見出し・チェックボックスの順に置く。 */
    @Unique
    private static final int INSANEAE_HEADING_TOP = 4;
    @Unique
    private static final int INSANEAE_CHECKBOX_TOP = 16;
    @Unique
    private static final int INSANEAE_EXTRA_HEIGHT = 40;

    @Unique
    private AECheckbox insaneae$bigAmounts;

    private TerminalSettingsScreenMixin(MEStorageScreen<C> parent, String stylePath) {
        super(parent, stylePath);
    }

    @Inject(method = "<init>", at = @At("TAIL"))
    private void insaneae$createOption(MEStorageScreen<C> parent, CallbackInfo ci) {
        imageHeight += INSANEAE_EXTRA_HEIGHT;
        AECheckbox checkbox = new AECheckbox(0, 0, 180, 14, style,
                Component.translatable("gui.insaneae.terminal_settings.big_amounts"));
        checkbox.setSelected(InsaneAEClientConfig.terminalBigAmounts());
        checkbox.setChangeListener(() -> InsaneAEClientConfig.setTerminalBigAmounts(checkbox.isSelected()));
        insaneae$bigAmounts = checkbox;
    }

    @Inject(method = "init", at = @At("TAIL"), remap = true)
    private void insaneae$placeOption(CallbackInfo ci) {
        insaneae$bigAmounts.setX(leftPos + 10);
        insaneae$bigAmounts.setY(topPos + insaneae$baseHeight() + INSANEAE_CHECKBOX_TOP);
        addRenderableWidget(insaneae$bigAmounts);
    }

    @Override
    public void drawBG(GuiGraphics graphics, int offsetX, int offsetY, int mouseX, int mouseY, float partialTicks) {
        int baseHeight = insaneae$baseHeight();
        BackgroundGenerator.draw(imageWidth, baseHeight + INSANEAE_EXTRA_HEIGHT, graphics, offsetX, offsetY);
        graphics.drawString(font, Component.translatable("gui.insaneae.terminal_settings.title"),
                offsetX + 8, offsetY + baseHeight + INSANEAE_HEADING_TOP,
                style.getColor(PaletteColor.DEFAULT_TEXT_COLOR).toARGB(), false);
    }

    @Unique
    private int insaneae$baseHeight() {
        GeneratedBackground background = style.getGeneratedBackground();
        return background != null ? background.getHeight() : imageHeight - INSANEAE_EXTRA_HEIGHT;
    }
}
