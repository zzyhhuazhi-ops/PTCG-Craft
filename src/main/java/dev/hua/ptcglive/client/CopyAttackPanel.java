package dev.hua.ptcglive.client;

import dev.hua.ptcglive.client.PtcgLiveTableLayout.Rect;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.util.function.DoubleSupplier;

/** Copied attack rows float over the attacking card; all submission goes through the table gate. */
final class CopyAttackPanel {
    private CopyAttackPanel() { }
    static final long PRESS_NS=200_000_000L;
    record Tap(long start,String face,AttackButton button,int index,int count) {
        long end(){return start+PRESS_NS;}
    }
    static Rect card(int width,int height) {
        int h=Math.min(Math.round(height*.54f),Math.round((width-24)*88f/63f));
        int w=Math.round(h*63f/88f);
        int shift=Math.min(Math.round(height*.065f),Math.max(0,(width-w)/2-12));
        return new Rect((width-w)/2+shift,(int)(height*.435),w,h);
    }
    static Rect row(int width,int height,int scale,int index,int count) {
        int w=Math.min(width-24*scale,Math.max(170*scale,(int)(height*.56)));
        int h=Math.max(32*scale,(int)(height*.09));
        int y=Math.min((int)(height*(count==1?.72:.65)),height-34*scale-count*h-(count-1)*5*scale);
        return new Rect((width-w)/2,y+index*(h+5*scale),w,h);
    }
    // 30 fps choice onset: card at frame 61, heading at 62, row at 64, settled at 65.
    static double progress(double ms,double start,double end) {
        return Math.clamp((ms-start)/(end-start),0,1);
    }
    private static final double[] LIFT={.25,.56,.58,.95,1};
    // Independent printed-art axes from the 30 fps reference. The first
    // width narrows as the face turns; the second and third poses are held.
    private static final double[] WIDTH={.471,.765,.765,.953,1};
    private static final double[] HEIGHT={.591,.789,.788,.953,1};
    static double lift(double ms) {return sample(ms,0,LIFT);}
    static double widthScale(double ms,double start) {return sample(ms,start,WIDTH);}
    static double heightScale(double ms,double start) {return sample(ms,start,HEIGHT);}
    private static double sample(double ms,double start,double[] poses) {
        double frame=Math.clamp(ms*.03,0,poses.length);
        int i=Math.min((int)frame,poses.length-1);
        double from=i==0?start:poses[i-1];
        return from+(poses[i]-from)*(frame-i);
    }
    static Rect heading(int width,int height,int scale) {
        int w=Math.min(width-24*scale,Math.max(190*scale,(int)(height*.64)));
        return new Rect((width-w)/2,(int)(height*.045),w,33*scale);
    }
    static final class AttackButton extends ButtonWidget {
        private final String detail;
        private final int tint,scale;
        private final boolean available;
        private final DoubleSupplier progress;
        AttackButton(Rect r,String title,String detail,int tint,int scale,boolean available,DoubleSupplier progress,PressAction submit) {
            super(r.x(),r.y(),r.width(),r.height(),Text.literal(title),submit,DEFAULT_NARRATION_SUPPLIER);
            this.detail=detail;this.tint=tint;this.scale=scale;this.available=available;this.progress=progress;
            setTooltip(net.minecraft.client.gui.tooltip.Tooltip.of(Text.literal(title+"\n"+detail)));
        }
        @Override protected void renderWidget(DrawContext c,int mx,int my,float delta) {
            double p=progress.getAsDouble();if(p<=0)return;
            drawFace(c,getX(),getY(),getWidth(),getHeight(),scale,p,-1);
        }
        void drawPressed(DrawContext c,Rect r,int k,double progress) {
            drawFace(c,r.x(),r.y(),r.width(),r.height(),k,1,progress);
        }
        private void drawFace(DrawContext c,int x,int y,int w,int h,int k,double p,double press) {
            var font=MinecraftClient.getInstance().textRenderer;
            c.getMatrices().push();c.getMatrices().translate(x+w*.5,y+h*.5-(1-p)*h*.55,3);
            float grow=(float)(.76+.24*p);c.getMatrices().scale(grow,grow,1);
            c.getMatrices().translate(-x-w*.5,-y-h*.5,0);
            BattleUi.round(c,x-5*k,y-5*k,w+10*k,h+10*k,9*k,fade(isSelected()?0x8865FFF0:0x4865FFF0,p));
            BattleUi.round(c,x-2*k,y-2*k,w+4*k,h+4*k,7*k,fade(press>=0?0xFFFFFFFF:0xFF8BFFF0,p));
            BattleUi.round(c,x,y,w,h,5*k,fade(available?tint:0xFFCED6DF,p));
            c.fillGradient(x+3*k,y+k,x+w-3*k,y+h-k,fade(0x55FFFFFF,p),fade(0x132C153C,p));
            if(press>=0){
                int radius=Math.max(1,(int)(h*(.10+.64*press)));
                BattleEffectMesh.ring(BattleEffects.mesh(c),x+w/2,y+h/2,radius,1,2*k,fade(0xCFFFFFFF,1-press));
            }
            int ink=fade(0xFF182C42,p);
            BattleUi.text(c,font,font.trimToWidth(getMessage().getString(),Math.max(1,w/k-18)),x+9*k,y+6*k,ink,false,k);
            BattleUi.text(c,font,font.trimToWidth(detail,Math.max(1,w/k-18)),x+9*k,y+h-13*k,ink,false,k);
            c.getMatrices().pop();
        }
        private static int fade(int argb,double p){return ((int)((argb>>>24)*Math.clamp(p,0,1))<<24)|(argb&0xFFFFFF);}
    }
}
