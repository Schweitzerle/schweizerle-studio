package app.schweizerle.extension.beeper.settings;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.LinearGradient;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.graphics.Path;
import android.view.View;

import app.schweizerle.extension.beeper.InboxFinish;
import app.schweizerle.extension.beeper.InboxHeader;
import app.schweizerle.extension.beeper.RowGlass;
import app.schweizerle.extension.beeper.SchemeColors;
import app.schweizerle.extension.beeper.Surfaces;

import static app.schweizerle.extension.beeper.settings.Options.*;

/** Static swatches isolate one property. Only the large stage combines the live draft and motion. */
final class StyleSample extends View {
    // One palette per theme. Samples are created again when the studio changes its theme.
    private final int PAPER=Palette.dark ? 0xff171822 : 0xfff4f5f9;
    private final int ROSE=tone(0xffff9a99), JADE=tone(0xff71dbcc), IRIS=tone(0xffb397fd);
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path=new Path();
    private final Choice choice;
    private final String value;
    private final InboxHeader header;

    StyleSample(Context context, Choice choice, int index) {
        super(context);
        this.choice=choice;
        value=choice.values[index];
        header=choice==BAR_STYLE || choice==HEADER_FINISH ? new InboxHeader() : null;
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private static int tone(int pastel) {
        return RowGlass.onPaper(pastel,Palette.dark ? 0xff000000 : 0xffffffff);
    }

    private void row(Canvas c, float y, String style, int i) {
        int hue=i==0 ? ROSE : JADE;
        if (!RowGlass.LIST_OFF.equals(style))
            RowGlass.drawSample(c,y,228,style,hue,IRIS,.96f,1,i==0,PAPER,IRIS,InboxFinish.NONE,0);
        PreviewView.avatar(c,46,y+31.5f,i,p,path);
        p.setColor(Palette.dark ? 0xe5f2f1f5 : 0xd81b222e);
        c.drawRoundRect(82,y+18,i==0 ? 145 : 164,y+26,4,4,p);
        p.setColor(Palette.dark ? 0x74e5e9f4 : 0x5a2a3444);
        c.drawRoundRect(82,y+35,i==0 ? 171 : 140,y+41,3,3,p);
        if (i==0) {
            p.setColor(hue);
            c.drawCircle(201,y+30,6,p);
        }
    }

    @Override protected void onDraw(Canvas c) {
        SchemeColors.sample(PAPER);
        try {
            render(c);
        } finally {
            SchemeColors.sample(0);
        }
    }

    private void render(Canvas c) {
        c.drawColor(PAPER);
        c.save();
        if (choice==LIST_STYLE || choice==BAR_STYLE) {
            float scale=Math.min(getWidth()/228f,getHeight()/126f);
            c.translate((getWidth()-scale*228)/2,(getHeight()-scale*126)/2);
            c.scale(scale,scale);
            if (choice==LIST_STYLE) {
                row(c,0,value,0);
                row(c,63,value,1);
            } else {
                p.setShader(new LinearGradient(0,0,228,126,Palette.dark ? 0xff483a52 : 0xffe9d9ee,Palette.dark ? 0xff183c45 : 0xffcfe7ea,Shader.TileMode.CLAMP));
                c.drawPaint(p);
                p.setShader(null);
                header.draw(c,228,0,1,PAPER,IRIS,value,1,ROSE,JADE,1,.58f,InboxFinish.NONE,0);
                p.setColor(Palette.INK);
                c.drawRoundRect(19,21,95,31,5,5,p);
                for (int i=0;i<3;i++) c.drawCircle(202,18+8*i,2.4f,p);
                row(c,57,RowGlass.LIST_OFF,1);
            }
        } else {
            // Zoom in on the avatar or the artwork, without scaling the sample labels.
            float scale=getHeight()/70f;
            c.translate(getWidth()*.5f,getHeight()*.5f);
            c.scale(scale,scale);
            if (choice==INBOX_FINISH) {
                p.setShader(new RadialGradient(0,0,69,Palette.dark ? 0xff654049 : 0xfff3d5d6,PAPER,Shader.TileMode.CLAMP));
                c.drawPaint(p);
                p.setShader(null);
                c.translate(-46,-31.5f);
                RowGlass.drawSample(c,0,196,RowGlass.LIST_OFF,ROSE,IRIS,.62f,.85f,true,PAPER,IRIS,value,1);
                PreviewView.avatar(c,46,31.5f,0,p,path);
            } else {
                c.translate(-130,-24);
                header.draw(c,214,0,1,PAPER,IRIS,Surfaces.BARS_MIST,1,0,0,.72f,.52f,value,1);
            }
        }
        c.restore();
    }
}
