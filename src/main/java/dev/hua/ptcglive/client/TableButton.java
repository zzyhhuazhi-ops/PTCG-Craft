package dev.hua.ptcglive.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Every battle action shares the same pill, focus, disabled and tooltip treatment. */
final class TableButton extends ButtonWidget {
    /** LABEL 只写居中文字（翻页的“1 / 3”），不画底也不响应点击。 */
    enum Style { NORMAL, PRIMARY, END_TURN, LIVE, LIVE_PRIMARY, LABEL }
    private final Style style;
    private final int scale;
    private final BattleMotion.ButtonHover focus=new BattleMotion.ButtonHover();
    private final BattleMotion.ButtonPress press=new BattleMotion.ButtonPress();
    private final java.util.function.LongSupplier clock;
    private net.minecraft.client.gui.tooltip.Tooltip detail;

    TableButton(PtcgLiveTableLayout.Rect area, String label, Style style, int scale, PressAction onPress) {
        this(area.x(), area.y(), area.width(), area.height(), label, style, scale, onPress);
    }
    TableButton(int x, int y, int width, int height, String label, Style style, int scale, PressAction onPress) {
        this(x,y,width,height,label,style,scale,onPress,System::nanoTime);
    }
    TableButton(int x, int y, int width, int height, String label, Style style, int scale, PressAction onPress,
                java.util.function.LongSupplier clock) {
        super(x, y, width, height, Text.literal(label), onPress, DEFAULT_NARRATION_SUPPLIER);
        this.style = style; this.scale = Math.max(1, scale);
        this.clock=clock;
    }

    @Override public void onPress() {
        if(!active||!visible||style==Style.LABEL)return;
        press.press(clock.getAsLong());
        super.onPress();
    }
    @Override public void setTooltip(net.minecraft.client.gui.tooltip.Tooltip tooltip) { detail=tooltip;super.setTooltip(null); }
    @Override protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        var font = MinecraftClient.getInstance().textRenderer;
        long now=clock.getAsLong();
        double hover=focus.sample(active&&isSelected(),now);
        if(active&&style!=Style.LABEL)BattleUi.buttonGlow(context,
            new PtcgLiveTableLayout.Rect(getX(),getY(),getWidth(),getHeight()),hover,press.sample(now),scale,
            style==Style.LIVE||style==Style.LIVE_PRIMARY);
        if (style == Style.LABEL)
            BattleUi.centeredText(context, font, font.trimToWidth(getMessage().getString(), Math.max(0, getWidth() / scale)),
                getX() + getWidth() / 2, getY() + (getHeight() - 8 * scale) / 2, BattleUi.MUTED, false, scale);
        else if(style==Style.LIVE||style==Style.LIVE_PRIMARY)BattleUi.liveButton(context,font,getMessage().getString(),new PtcgLiveTableLayout.Rect(getX(),getY(),getWidth(),getHeight()),active,hover,scale,style==Style.LIVE_PRIMARY);
        else BattleUi.button(context,font,getMessage().getString(),new PtcgLiveTableLayout.Rect(getX(),getY(),getWidth(),getHeight()),
            style==Style.PRIMARY||style==Style.END_TURN,active,hover,scale);
        if(detail!=null&&focus.tooltipReady(now))
            BattleUi.orderedTooltip(context,font,detail.getLines(MinecraftClient.getInstance()),mouseX,mouseY);
    }
}
