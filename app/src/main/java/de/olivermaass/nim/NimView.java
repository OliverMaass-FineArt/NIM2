package de.olivermaass.nim;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.SoundPool;
import android.os.SystemClock;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import java.util.Random;
import java.util.HashMap;
import java.util.HashSet;

/** A self-contained, native Canvas game. All artwork is original procedural vector geometry. */
public final class NimView extends View {
    private static final float W=960,H=540, WORLD=1440, FLOOR=408;
    private static final int CREAM=0xffffedc4, GOLD=0xffffce83, INK=0xff101923;
    private final Paint p=new Paint(3); private final Path path=new Path();
    private final SharedPreferences store; private PuzzleState puzzle;
    private final HashMap<Integer,Integer> pointers=new HashMap<>();
    private final HashSet<Integer> keys=new HashSet<>();
    private final float[] stars=new float[180], grass=new float[430], trees=new float[90];
    private final MediaPlayer music; private final SoundPool sounds; private final int[] notes=new int[3];
    private final int successSound; private boolean audio=true,active=true,closed=false;
    private static final int MENU=0,PLAY=1,PAUSE=2,END=3;
    private int mode=MENU,room=0,face=1, demoStep=-1, hint=0; private boolean hasSave=false;
    private float scale=1,ox=0,oy=0,x=115,y=FLOOR,vy=0,cam=0,lx=155,ly=300,time=0,idle=0;
    private float demoTimer=0, noteFlash=0, success=0, hold=0, notice=0, gateCooldown=0, jumpBuffer=0,coyote=0,intro=0;
    private int flashNote=-1; private String message=""; private long last=0;
    private boolean grounded=true;
    private final int[] mushroomColors={0xfff4bd86,0xff85c9c4,0xffb5a4df};
    public NimView(Context ctx){
        super(ctx); setFocusable(true);setFocusableInTouchMode(true);requestFocus();
        store=ctx.getSharedPreferences("nim_save_v1",Context.MODE_PRIVATE);audio=store.getBoolean("audio",true);hasSave=store.getBoolean("hasSave",false);
        puzzle=new PuzzleState(store.getInt("mask",0)); room=clampRoom(store.getInt("room",0));
        Random r=new Random(84127); for(int i=0;i<stars.length;i++)stars[i]=r.nextFloat();for(int i=0;i<grass.length;i++)grass[i]=r.nextFloat();for(int i=0;i<trees.length;i++)trees[i]=r.nextFloat();
        AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        sounds=new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build();
        notes[0]=sounds.load(ctx,R.raw.note_low,1);notes[1]=sounds.load(ctx,R.raw.note_mid,1);notes[2]=sounds.load(ctx,R.raw.note_high,1);successSound=sounds.load(ctx,R.raw.spark,1);
        music=MediaPlayer.create(ctx,R.raw.forest_music);if(music!=null){music.setLooping(true);music.setVolume(.48f,.48f);}
        setContentDescription("NIM – Die verlorenen Mondfunken. Interaktives Märchen.");
    }
    private int clampRoom(int r){r=Math.max(0,Math.min(3,r));while(r>0&&!puzzle.accessible(r))r--;return r;}
    private void save(){ if(!hasSave)return;store.edit().putBoolean("hasSave",true).putInt("mask",puzzle.mask()).putInt("room",room).putBoolean("audio",audio).apply(); }
    private void sound(int id){if(audio&&active&&!closed)sounds.play(id,.7f,.7f,1,0,1);}
    private void syncMusic(){if(music==null||closed)return;try{if(active&&audio) {if(!music.isPlaying())music.start();}else if(music.isPlaying())music.pause();}catch(IllegalStateException ignored){}}
    public void suspend(){active=false; pointers.clear();keys.clear();hold=0;if(mode==PLAY)mode=PAUSE;save();syncMusic();}
    public void resume(){active=true;last=0;syncMusic();invalidate();}
    public void close(){closed=true;if(music!=null)music.release();sounds.release();}
    public boolean back(){if(mode==PLAY){mode=PAUSE;save();pointers.clear();keys.clear();}else if(mode==PAUSE){mode=PLAY;}else if(mode==END){mode=MENU;}else return false;invalidate();return true;}
    private void begin(boolean fresh){if(fresh){puzzle=new PuzzleState(0);room=0;}else room=clampRoom(room);hasSave=true;enter(room);mode=room==3?END:PLAY;intro=fresh?6.4f:0;save();}
    private void enter(int next){intro=0;room=next;x=115;y=ground(x);vy=0;grounded=true;cam=0;lx=x+55;ly=y-112;idle=0;demoStep=-1;demoTimer=0;noteFlash=0;success=0;hold=0;hint=0;notice=0;gateCooldown=0;pointers.clear();keys.clear();save();}
    private void toggleAudio(){audio=!audio;store.edit().putBoolean("audio",audio).apply();syncMusic();}
    private void newGame(){if(!hasSave){begin(true);return;}new AlertDialog.Builder(getContext()).setTitle("Ein neuer Traum?").setMessage("Der bisherige Spielstand wird ersetzt.").setNegativeButton("Abbrechen",null).setPositiveButton("Neu beginnen",(d,w)->begin(true)).show();}
    private static float clamp(float a,float lo,float hi){return Math.max(lo,Math.min(hi,a));}
    private static float sin(float a){return (float)Math.sin(a);} private static float cos(float a){return (float)Math.cos(a);}
    private static int mix(int a,int b,float f){f=clamp(f,0,1);return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*f),(int)(Color.green(a)+(Color.green(b)-Color.green(a))*f),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*f));}
    private float ground(float xx){return FLOOR+8*sin(xx*.006f)+4*sin(xx*.016f);}
    private boolean near(){return Math.abs(x-700)<235;}
    private boolean held(int code){return pointers.containsValue(code)||keys.contains(code);}
    private void showMessage(String m){message=m;notice=3.0f;}
    private void award(){success=2.5f;hold=0;demoStep=-1;noteFlash=0;hint=0;sound(successSound);save();showMessage("Ein Mondfunke ist zurück!");}
    private void playNote(int n){if(!near()||room!=0||puzzle.solved(0)||demoStep>=0)return;flashNote=n;noteFlash=.42f;sound(notes[n]);if(puzzle.note(n))award();}
    private void replay(){if(room==0&&!puzzle.solved(0)&&near()){puzzle.reset(0);demoStep=0;demoTimer=.82f;flashNote=PuzzleState.melodyAt(0);noteFlash=.48f;sound(notes[flashNote]);}}
    private void rotate(int d){if(room==1&&near()&&!puzzle.solved(1)){puzzle.rotate(d);sound(notes[1]);if(puzzle.align())award();}}
    private void action(){if(puzzle.solved(room))return;if(!near()){showMessage("Lumi zeigt dir den Weg.");return;}if(room==0)replay();else if(room==1)rotate(1);}
    private void update(float dt){time+=dt;if(mode!=PLAY)return;if(intro>0){intro=Math.max(0,intro-dt);return;}
        success=Math.max(0,success-dt);noteFlash=Math.max(0,noteFlash-dt);notice=Math.max(0,notice-dt);gateCooldown=Math.max(0,gateCooldown-dt);
        if(demoStep>=0){demoTimer-=dt;if(demoTimer<=0){demoStep++;if(demoStep>=PuzzleState.melodyLength()){demoStep=-1;}else{demoTimer=.82f;flashNote=PuzzleState.melodyAt(demoStep);noteFlash=.48f;sound(notes[flashNote]);}}}
        float move=(held(2)?1:0)-(held(1)?1:0);if(move!=0){face=move>0?1:-1;idle=0;}else idle+=dt;
        if(grounded)coyote=.13f;else coyote=Math.max(0,coyote-dt);jumpBuffer=Math.max(0,jumpBuffer-dt);
        if(jumpBuffer>0&&coyote>0){vy=-435;grounded=false;coyote=0;jumpBuffer=0;}
        x=clamp(x+move*235*dt,35,WORLD-38);float floor=ground(x);if(grounded&&vy>=0){y=floor;}else{vy+=1050*dt;y+=vy*dt;if(y>=floor){y=floor;vy=0;grounded=true;}}
        if(x>WORLD-100){if(puzzle.canAdvance(room)){int next=room+1;enter(next);if(next==3){mode=END;sound(successSound);}return;}x=WORLD-100;if(gateCooldown==0){showMessage("Hier fehlt noch ein Mondfunke.");gateCooldown=3;}}
        cam+=(clamp(x-410,0,WORLD-W)-cam)*Math.min(1,dt*4.5f);
        float tx=x+face*58,ty=y-105+sin(time*2.7f)*12;
        if(!puzzle.solved(room)&&Math.abs(x-700)<320&&idle>1.3f){tx=700+cos(time*1.1f)*56;ty=282+sin(time*1.8f)*19;}
        if(room==2&&near()&&held(4)&&!puzzle.solved(2)){tx=786;ty=285;hold+=dt;if(hold>=1.15f){hold=0;if(puzzle.comfort())award();else sound(notes[puzzle.courage()%3]);}}else hold=0;
        if(idle>9&&near()&&!puzzle.solved(room))hint=1;
        lx+=(tx-lx)*Math.min(1,dt*3.4f);ly+=(ty-ly)*Math.min(1,dt*3.4f);
    }
    @Override protected void onDraw(Canvas c){super.onDraw(c);long now=SystemClock.uptimeMillis();float dt=last==0?0:Math.min(.045f,(now-last)/1000f);last=now;if(active&&!closed)update(dt);
        scale=Math.min(getWidth()/W,getHeight()/H);ox=(getWidth()-W*scale)/2;oy=(getHeight()-H*scale)/2;
        c.drawColor(0xff0a121e);c.save();c.translate(ox,oy);c.scale(scale,scale);c.clipRect(0,0,W,H);
        int scene=(mode==MENU)?0:room;float camera=mode==MENU?0:cam;
        landscape(c,scene,camera);c.save();c.translate(-camera,0);drawScene(c,scene);if(mode==MENU){drawNim(c,285,ground(285),1,false,0);drawLumi(c,365,286,1);}else if(mode==END){drawNim(c,650,ground(650),1,false,0);drawLumi(c,716,265,1);}else{drawNim(c,x,y,face,Math.abs((held(2)?1:0)-(held(1)?1:0))>0&&mode==PLAY,idle);drawLumi(c,lx,ly,room==2&&held(4)?1.6f:1);}c.restore();foreground(c,camera);
        if(mode==MENU)menu(c);else if(mode==END)ending(c);else{hud(c);if(mode==PAUSE)pause(c);else if(intro>0)introScene(c);}
        c.restore();if(active&&!closed)postInvalidateOnAnimation();
    }
    private void color(int c){p.reset();p.setAntiAlias(true);p.setColor(c);}
    private void rect(Canvas c,float l,float t,float r,float b,int v){color(v);c.drawRect(l,t,r,b,p);}
    private void oval(Canvas c,float l,float t,float r,float b,int v){color(v);c.drawOval(l,t,r,b,p);}
    private void circle(Canvas c,float a,float b,float r,int v){color(v);c.drawCircle(a,b,r,p);}
    private void round(Canvas c,float l,float t,float r,float b,float rad,int v){color(v);c.drawRoundRect(l,t,r,b,rad,rad,p);}
    private void line(Canvas c,float x1,float y1,float x2,float y2,float stroke,int v){color(v);p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x1,y1,x2,y2,p);}
    private void shape(Canvas c,int v){color(v);c.drawPath(path,p);}
    private void text(Canvas c,String s,float x,float y,float size,int v,boolean bold,boolean center){color(v);p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);c.drawText(s,x,y,p);}
    private void serif(Canvas c,String s,float x,float y,float size,int v){color(v);p.setTypeface(Typeface.create("serif",Typeface.NORMAL));p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
    private void glow(Canvas c,float x,float y,float radius,int rgb,int a){color(0xffffffff);p.setShader(new RadialGradient(x,y,radius,new int[]{(a<<24)|(rgb&0xffffff),((a/3)<<24)|(rgb&0xffffff),rgb&0xffffff},new float[]{0,.38f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,radius,p);p.setShader(null);}
    private void landscape(Canvas c,int s,float camera){
        int[] top={0xff182b41,0xff21263c,0xff152c37,0xff222740};int[] bottom={0xff718c88,0xff958b99,0xff6e9a98,0xff9a9297};
        color(0xffffffff);p.setShader(new LinearGradient(0,0,0,H,top[s],bottom[s],Shader.TileMode.CLAMP));c.drawRect(0,0,W,H,p);p.setShader(null);
        float moonX=745-camera*.08f,moonY=116;glow(c,moonX,moonY,180,0xffe6d5aa,65);circle(c,moonX,moonY,54,0xffe9e3c9);circle(c,moonX+21,moonY-13,51,top[s]);
        for(int i=0;i<stars.length;i+=3){float xx=(stars[i]*1100-camera*.035f+1100)%1100, yy=stars[i+1]*245+15;float a=.5f+.5f*sin(time*.8f+i);circle(c,xx,yy,.65f+stars[i+2]*1.3f,((int)(80+a*125)<<24)|0xe8edcb);}
        for(int layer=0;layer<3;layer++){float shift=camera*(.14f+layer*.15f);int v=mix(bottom[s],INK,.28f+layer*.24f);float base=260+layer*55;path.reset();path.moveTo(0,H);path.lineTo(0,base+22*sin(shift*.008f));for(int i=0;i<=12;i++){float xx=i*90;path.quadTo(xx-45,base+40*sin((xx-45+shift)*.009f+layer*2),xx,base+28*sin((xx+shift)*.009f+layer*2));}path.lineTo(W,H);path.close();shape(c,v);
            for(int i=0;i<9;i++){float xx=i*152-shift%152-95;float height=100+trees[(i+layer*11)%trees.length]*120;tree(c,xx,base+38,height,v,layer);}}
        for(int i=0;i<4;i++){float xx=(i*380-camera*.22f+sin(time*.1f+i)*18+1600)%1600-180;glow(c,xx,350+i%2*34,240,0xffa4c6bf,18);}
    }
    private void tree(Canvas c,float x,float y,float h,int v,int layer){c.save();c.translate(x,y);float w=h*.09f;path.reset();path.moveTo(-w*2,8);path.cubicTo(-w,-25,w*.2f,-h*.6f,-w*.5f,-h);path.cubicTo(w*1.5f,-h*.9f,w*.7f,-h*.35f,w*2,6);path.close();shape(c,v);for(int i=0;i<3;i++){float yy=-h*(.45f+i*.17f),sign=i%2==0?1:-1;path.reset();path.moveTo(0,yy+12);path.quadTo(sign*h*.16f,yy-5,sign*h*.30f,yy-h*.27f);path.quadTo(sign*h*.15f,yy-h*.08f,0,yy+2);path.close();shape(c,v);}if(layer<2){oval(c,-h*.30f,-h*1.08f,h*.28f,-h*.66f,v);oval(c,-h*.43f,-h*.86f,h*.01f,-h*.60f,v);oval(c,-h*.04f,-h*.94f,h*.40f,-h*.63f,v);}c.restore();}
    private void terrain(Canvas c){path.reset();path.moveTo(-20,H);path.lineTo(-20,ground(-20));for(int i=0;i<=WORLD+30;i+=12)path.lineTo(i,ground(i));path.lineTo(WORLD+30,H);path.close();shape(c,0xff111e29);for(int i=0;i<grass.length;i++){float xx=i*3.4f,yy=ground(xx)+2,h=5+grass[i]*17;int v=i%5==0?0xff547a73:0xff243f44;path.reset();path.moveTo(xx-2,yy);path.quadTo(xx-4+sin(time*1.3f+i)*3,yy-h*.45f,xx+sin(i)*8,yy-h);path.quadTo(xx+3,yy-h*.4f,xx+2,yy);path.close();shape(c,v);}}
    private void plant(Canvas c,float x,float y,float h,int seed){float sway=sin(time*1.2f+seed)*4;int v=0xff2e5354;line(c,x,y,x+sway,y-h,3,v);for(int i=0;i<3;i++){float yy=y-h*.25f-i*h*.23f,sign=i%2==0?1:-1;path.reset();path.moveTo(x,yy);path.quadTo(x+sign*17,yy-23,x+sign*25,yy-20);path.quadTo(x+sign*24,yy-2,x,yy);shape(c,v);}float d=(float)Math.hypot(lx-x,ly-(y-h));int bloom=mix(0xff6a9690,CREAM,clamp(1-d/150,0,1));circle(c,x+sway,y-h,4,bloom);if(d<115)glow(c,x+sway,y-h,24,GOLD,30);}
    private void drawScene(Canvas c,int s){terrain(c);for(int i=0;i<25;i++){float xx=48+i*57+trees[i]*24;if(Math.abs(xx-700)>230)plant(c,xx,ground(xx),18+trees[i+4]*37,i);}
        for(int i=0;i<24;i++){float xx=70+i*59+sin(time*.55f+i)*16,yy=275+sin(i*1.77f+time*.6f)*56;float alpha=.5f+.5f*sin(time*1.3f+i*2);glow(c,xx,yy,12,GOLD,(int)(25+30*alpha));circle(c,xx,yy,1.5f,((int)(100+alpha*130)<<24)|0xffe2a8);}
        if(s==0)drawMushrooms(c);else if(s==1)drawShadow(c);else if(s==2)drawCreature(c);else drawMoonTree(c);
        if(s<3){drawGate(c);if(puzzle.solved(s)){float sy=224+sin(time*2)*6;glow(c,700,sy,45,GOLD,120);diamond(c,700,sy,10,GOLD);}}
        if(success>0&&s<3){for(int i=0;i<18;i++){float a=i*6.283f/18,r=(2.5f-success)*45+20;diamond(c,700+cos(a)*r,240+sin(a)*r,2+success*.7f,CREAM);}}
    }
    private void diamond(Canvas c,float x,float y,float r,int v){path.reset();path.moveTo(x,y-r);path.lineTo(x+r*.60f,y);path.lineTo(x,y+r);path.lineTo(x-r*.60f,y);path.close();shape(c,v);}
    private void drawGate(Canvas c){float gx=1330,gy=ground(gx);boolean open=puzzle.solved(room);int col=0xff233b42;path.reset();path.moveTo(gx-64,gy);path.cubicTo(gx-80,gy-135,gx-50,gy-190,gx,gy-196);path.cubicTo(gx+55,gy-191,gx+80,gy-120,gx+64,gy);path.lineTo(gx+40,gy);path.cubicTo(gx+45,gy-120,gx+30,gy-164,gx,gy-166);path.cubicTo(gx-30,gy-163,gx-45,gy-120,gx-40,gy);path.close();shape(c,col);
        if(!open){round(c,gx-40,gy-145,gx+40,gy,34,0xff182632);for(int i=0;i<5;i++)line(c,gx-30+i*15,gy-132,gx-30+i*15,gy,3,0xff486466);diamond(c,gx,gy-80,11,0xff88a2a0);}else{glow(c,gx,gy-90,110,GOLD,75);for(int i=0;i<5;i++)diamond(c,gx-26+i*13,gy-60+sin(time*2+i)*18,3,GOLD);}
    }
    private void drawMushrooms(Canvas c){
        float gy=ground(700);oval(c,510,gy-12,890,gy+20,0xff253f42);for(int i=0;i<3;i++){float xx=605+i*95,yy=ground(xx),h=65+i%2*14;boolean lit=flashNote==i&&noteFlash>0;int col=mushroomColors[i];glow(c,xx,yy-h,lit?95:45,col,lit?180:45);path.reset();path.moveTo(xx-10,yy);path.quadTo(xx-14,yy-h*.8f,xx-5,yy-h);path.lineTo(xx+8,yy-h);path.quadTo(xx+13,yy-h*.5f,xx+9,yy);path.close();shape(c,0xffb4b1a0);path.reset();path.moveTo(xx-44,yy-h+8);path.cubicTo(xx-45,yy-h-45,xx+42,yy-h-49,xx+45,yy-h+8);path.quadTo(xx,yy-h+22,xx-44,yy-h+8);shape(c,lit?mix(col,CREAM,.7f):col);for(int j=0;j<4;j++)circle(c,xx-25+j*15,yy-h-4-sin(j)*11,3.8f,0xffe6dfc9);symbol(c,xx,yy-h-20,i,8);}
        // Four visual beats remain visible for children who cannot hear the music.
        for(int i=0;i<PuzzleState.melodyLength();i++){float xx=646+i*36;int mc=mushroomColors[PuzzleState.melodyAt(i)];if(i<puzzle.notes()||demoStep==i)glow(c,xx,255,24,mc,125);circle(c,xx,255,10,mc);symbol(c,xx,255,PuzzleState.melodyAt(i),5);if(i<puzzle.notes())circle(c,xx,269,2.5f,CREAM);}
        if(near()&&!puzzle.solved(0)){if(hint==1||demoStep>=0)glow(c,700,253,85,GOLD,30);}
    }
    private void bird(Canvas c,float x,float y,float angle,float sc,int col){c.save();c.translate(x,y);c.rotate(angle);c.scale(sc,sc);path.reset();path.moveTo(-45,4);path.cubicTo(-28,-2,-18,-16,-7,-13);path.cubicTo(-13,-49,17,-50,20,-7);path.cubicTo(32,-9,39,-4,45,2);path.lineTo(34,8);path.quadTo(13,28,-7,15);path.lineTo(-37,22);path.lineTo(-27,9);path.close();shape(c,col);c.restore();}
    private void symbol(Canvas c,float x,float y,int i,float r){
        if(i==0){circle(c,x,y,r*.54f,INK);}else if(i==1){circle(c,x-r*.6f,y,r*.4f,INK);circle(c,x+r*.6f,y,r*.4f,INK);}else{path.reset();path.moveTo(x,y-r*.8f);path.lineTo(x+r*.75f,y+r*.65f);path.lineTo(x-r*.75f,y+r*.65f);path.close();shape(c,INK);}
    }
    private void introScene(Canvas c){
        float t=6.4f-intro;rect(c,0,0,W,H,0xe0122535);glow(c,480,200,215,GOLD,72);
        float shake=t>1.3f&&t<2.1f?sin(t*43)*8:0;
        circle(c,480+shake,200,85,0xfff0dfb5);oval(c,443+shake,174,455+shake,189,INK);oval(c,505+shake,174,517+shake,189,INK);
        if(t>1.3f&&t<2.1f)oval(c,464+shake,206,496+shake,237,0xff8d7965);else{color(0xff9f8a70);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawArc(460,195,500,219,0,180,false,p);}
        if(t>1.7f){for(int i=0;i<3;i++){float u=clamp((t-1.7f)*.34f,0,1);float xx=480+(i-1)*250*u+sin(t*3+i)*8, yy=200+u*(125+i*35);glow(c,xx,yy,40,GOLD,120);diamond(c,xx,yy,9,GOLD);}}
        serif(c,t<1.3f?"Eines Nachts …":t<2.5f?"HATSCHI!":"Drei Mondfunken fallen in den Wald.",480,385,29,CREAM);
        if(t>2.5f)text(c,"NIM und Lumi machen sich auf den Weg.",480,424,19,0xffbad4cb,false,true);
        text(c,"Tippen zum Weiterträumen",480,502,15,0xffb1c6c4,false,true);
    }
    private void drawShadow(Canvas c){float gy=ground(700);round(c,565,174,835,gy,70,0xff304750);round(c,580,190,820,gy-12,61,0xffb3bcaa);glow(c,700,280,130,0xffebdfb0,100);circle(c,700,279,79,0xffcbd0ba);bird(c,700,279,0,1.16f,0xff91a499);bird(c,700,279,(puzzle.shadow()-4)*60,1.06f,puzzle.solved(1)?0xff557c72:0xff263c47);circle(c,700,279,4,GOLD);
        line(c,625,gy,775,gy,5,0xff455f61);circle(c,700,gy-22,27,0xff172d39);circle(c,700,gy-22,21,0xffb1ab83);line(c,700,gy-22,700+cos(puzzle.shadow()*1.047f)*17,gy-22+sin(puzzle.shadow()*1.047f)*17,4,INK);
        if(hint>0&&!puzzle.solved(1))glow(c,700,279,85,GOLD,55);
    }
    private void drawCreature(Canvas c){float xx=758,gy=ground(xx);int n=puzzle.courage();if(puzzle.solved(2))n=3;float wob=sin(time*1.6f)*3;glow(c,xx,gy-72,125,0xffb6e2d0,25+n*17);oval(c,xx-94,gy-112+wob,xx+94,gy+4,0xff314c55);oval(c,xx-55,gy-153+wob,xx+65,gy-50+wob,0xff314c55);oval(c,xx-62,gy-168+wob,xx-35,gy-112+wob,0xff314c55);oval(c,xx+32,gy-169+wob,xx+60,gy-111+wob,0xff314c55);oval(c,xx-36,gy-120+wob,xx-20,gy-102+wob,CREAM);oval(c,xx+9,gy-120+wob,xx+25,gy-102+wob,CREAM);circle(c,xx-26,gy-111+wob,3,INK);circle(c,xx+19,gy-111+wob,3,INK);color(0xffc2d3b9);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawArc(xx-14,gy-99+wob,xx+11,gy-82+wob,n>1?0:180,180,false,p);
        for(int i=0;i<3;i++){float xx2=xx-38+i*38;diamond(c,xx2,gy-187,8,i<n?GOLD:0xff63817f);if(i<n)glow(c,xx2,gy-187,22,GOLD,90);}
        if(near()&&held(4)&&!puzzle.solved(2)){color(GOLD);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(5);c.drawArc(xx-102,gy-179,xx+102,gy+6,-90,360*hold/1.15f,false,p);}
    }
    private void drawMoonTree(Canvas c){float xx=720,gy=ground(xx);tree(c,xx,gy,220,0xff263d49,0);for(int i=0;i<12;i++){float a=i*.9f,px=xx+cos(a)*95,py=gy-170+sin(a)*70;glow(c,px,py,33,GOLD,90);diamond(c,px,py,5,GOLD);}}
    private void drawNim(Canvas c,float x,float y,int facing,boolean running,float idle){
        oval(c,x-27,ground(x)-2,x+27,ground(x)+6,0x55202732);c.save();c.translate(x,y);c.scale(facing,1);float bob=running?sin(time*18)*2:sin(time*2)*1.5f;float stride=running?sin(time*18)*11:0;float crouch=idle>16?9:0;c.translate(0,bob+crouch);int body=0xff101a24,edge=0xff344b52;
        line(c,-10,-20,-12+stride,-5-crouch,11,body);line(c,10,-20,12-stride,-5-crouch,11,body);oval(c,-21+stride,-9-crouch,-3+stride,0-crouch,body);oval(c,3-stride,-9-crouch,21-stride,0-crouch,body);
        oval(c,-24,-53,-9,-18,body);oval(c,12,-53,27,-19,body);oval(c,-22,-55,23,-14,body);
        float ear=sin(time*3.1f)*4+(running?6:0);path.reset();path.moveTo(-21,-69);path.cubicTo(-40-ear,-89,-43-ear,-120,-32-ear,-121);path.cubicTo(-17,-121,-14,-97,-9,-77);path.close();shape(c,edge);path.reset();path.moveTo(5,-77);path.cubicTo(9,-99,18+ear,-126,30+ear,-119);path.cubicTo(41+ear,-112,26,-85,19,-68);path.close();shape(c,edge);oval(c,-31,-91,31,-40,edge);oval(c,-29,-89,29,-42,body);
        boolean blink=(time%5.3f)>.5f&&(time%5.3f)<.64f;float eye=idle>16||blink?2:11;oval(c,-13,-69-eye/2,-3,-69+eye/2,CREAM);oval(c,6,-69-eye/2,16,-69+eye/2,CREAM);if(eye>3){circle(c,-6,-69,2,INK);circle(c,13,-69,2,INK);}c.restore();
    }
    private void drawLumi(Canvas c,float x,float y,float power){float r=12+sin(time*4)*1.2f;glow(c,x,y,126*power,GOLD,80);glow(c,x,y,48*power,CREAM,150);oval(c,x-r,y-r,x+r,y+r,0xffffe0a1);circle(c,x-3,y-3,7,0xfffff8dd);circle(c,x-4,y,1.6f,0xff796d52);circle(c,x+4,y,1.6f,0xff796d52);for(int i=0;i<4;i++){float xx=x+sin(time*2+i*2)*(20+i*8),yy=y+cos(time*2+i*2)*(12+i*4);diamond(c,xx,yy,2.4f,GOLD);}}
    private void foreground(Canvas c,float camera){for(int i=0;i<10;i++){float xx=i*130-(camera*1.25f)%130-50,yy=550,h=24+trees[i+35]*70;path.reset();path.moveTo(xx-12,yy);path.quadTo(xx-21,yy-h*.5f,xx-24+sin(time+i)*4,yy-h);path.quadTo(xx+2,yy-h*.45f,xx+5,yy);path.close();shape(c,0xff0b1520);}}
    private void button(Canvas c,float x,float y,float w,float h,String label,boolean primary){round(c,x,y,x+w,y+h,Math.min(22,h/2),primary?0xffe7d5a5:0xdd20343e);text(c,label,x+w/2,y+h/2+6,19,primary?INK:CREAM,true,true);}
    private void menu(Canvas c){round(c,467,44,918,490,28,0xd9132534);serif(c,"N I M",692,132,72,CREAM);serif(c,"Die verlorenen Mondfunken",692,169,22,CREAM);line(c,582,191,802,191,1,0xff9f9e89);text(c,"Ein kleines Abenteuer in einer großen Traumwelt",692,224,14,0xffc1d0cd,false,true);
        if(hasSave){button(c,554,251,276,51,"Weiterträumen",true);button(c,554,313,276,51,"Neues Abenteuer",false);}else button(c,554,270,276,58,"Abenteuer beginnen",true);
        button(c,554,384,276,47,audio?"Musik & Klang: an":"Musik & Klang: aus",false);text(c,"FLÜSTERWALD  ·  0.1.0",692,464,12,0xffa1b7b7,false,true);
    }
    private void hud(Canvas c){String[] names={"Das Pilzkonzert","Der verlorene Schatten","Ein scheuer Freund"};round(c,21,16,294,72,18,0xc9172935);text(c,"FLÜSTERWALD  /  "+(room+1),39,36,11,0xffa6c4bd,true,false);text(c,names[Math.min(room,2)],39,59,20,CREAM,true,false);
        for(int i=0;i<3;i++){float xx=780+i*27;diamond(c,xx,41,9,puzzle.solved(i)?GOLD:0xff657d83);if(puzzle.solved(i))glow(c,xx,41,20,GOLD,70);}button(c,881,18,57,47,"Ⅱ",false);
        String instruction=puzzle.solved(room)?"Der Weg ist frei – entdecke, was dahinter liegt.":!near()?"Folge Lumi nach rechts.":room==0?(demoStep>=0?"Schau und hör gut zu …":"Spiele die vier Pilztöne nach."):room==1?"Drehe den Vogelschatten, bis er in die Vorlage passt.":"Halte Lumis Licht, um den kleinen Freund zu beruhigen.";
        round(c,160,82,800,123,17,0xd4172935);text(c,instruction,480,108,17,CREAM,false,true);
        if(notice>0){round(c,282,133,678,168,16,0xdf273d43);text(c,message,480,156,15,GOLD,true,true);}
        control(c,66,477,"‹",held(1));control(c,158,477,"›",held(2));control(c,794,477,"↑",held(3));control(c,886,477,"✧",held(4));
        if(near()&&!puzzle.solved(room)){
            if(room==0){for(int i=0;i<3;i++){float xx=350+i*75;round(c,xx,441,xx+65,510,21,0xe5233944);circle(c,xx+32.5f,475,17,mushroomColors[i]);symbol(c,xx+32.5f,475,i,8);if(flashNote==i&&noteFlash>0)glow(c,xx+32.5f,475,32,mushroomColors[i],95);}text(c,"✧ = Vormachen",460,529,12,CREAM,false,true);}
            if(room==1){button(c,350,448,100,57,"↶",false);button(c,510,448,100,57,"↷",false);}
            if(room==2){text(c,"✧ gedrückt halten",480,485,17,CREAM,true,true);}
        }
    }
    private void control(Canvas c,float x,float y,String s,boolean pressed){circle(c,x,y,38,pressed?0xcde1d6ae:0xc9253b48);color(0x779bb5b0);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.3f);c.drawCircle(x,y,37,p);text(c,s,x,y+11,32,pressed?INK:CREAM,true,true);}
    private void pause(Canvas c){rect(c,0,0,W,H,0x99101a24);round(c,293,85,667,460,30,0xf21e3442);serif(c,"Eine kleine Pause",480,145,30,CREAM);button(c,342,176,276,56,"Weiterträumen",true);button(c,342,248,276,52,audio?"Musik & Klang: an":"Musik & Klang: aus",false);button(c,342,316,276,52,"Rätsel neu versuchen",false);button(c,342,384,276,48,"Zum Hauptmenü",false);}
    private void ending(Canvas c){round(c,172,40,788,267,28,0xe51e3442);serif(c,"Der Wald leuchtet wieder",480,101,39,CREAM);text(c,"Drei Mondfunken haben den Flüsterwald geweckt.",480,145,20,CREAM,false,true);text(c,"NIM und Lumi sagen Danke!",480,176,18,0xffb6d2c8,false,true);for(int i=0;i<3;i++){glow(c,444+i*36,221,24,GOLD,110);diamond(c,444+i*36,221,11,GOLD);}button(c,340,442,280,58,"Zum Hauptmenü",true);}
    private boolean box(float x,float y,float a,float b,float w,float h){return x>=a&&x<=a+w&&y>=b&&y<=b+h;}
    private void touchDown(float xx,float yy,int id){
        if(mode==PLAY&&intro>0){intro=0;return;}
        if(mode==MENU){if(hasSave&&box(xx,yy,554,251,276,51))begin(false);else if(hasSave&&box(xx,yy,554,313,276,51))newGame();else if(!hasSave&&box(xx,yy,554,270,276,58))begin(true);else if(box(xx,yy,554,384,276,47))toggleAudio();return;}
        if(mode==END){if(box(xx,yy,340,442,280,58))mode=MENU;return;}
        if(mode==PAUSE){if(box(xx,yy,342,176,276,56))mode=PLAY;else if(box(xx,yy,342,248,276,52))toggleAudio();else if(box(xx,yy,342,316,276,52)){puzzle.reset(room);demoStep=-1;hold=0;hint=0;mode=PLAY;}else if(box(xx,yy,342,384,276,48)){save();mode=MENU;}return;}
        if(box(xx,yy,881,18,57,47)){mode=PAUSE;pointers.clear();keys.clear();save();return;}
        int ctl=controlAt(xx,yy);if(ctl!=0){pointers.put(id,ctl);if(ctl==3)jumpBuffer=.16f;if(ctl==4)action();return;}
        if(!near()||puzzle.solved(room))return;
        if(room==0){for(int i=0;i<3;i++)if(box(xx,yy,350+i*75,441,65,69)||box(xx+cam,yy,560+i*95,285,90,115)){playNote(i);return;}}
        if(room==1){if(box(xx,yy,350,448,100,57))rotate(-1);else if(box(xx,yy,510,448,100,57)||box(xx+cam,yy,565,174,270,230))rotate(1);}
    }
    private int controlAt(float x,float y){if(y<435||y>527)return 0;if(x>=20&&x<=111)return 1;if(x>=113&&x<=203)return 2;if(x>=750&&x<=838)return 3;if(x>=842&&x<=932)return 4;return 0;}
    @Override public boolean onTouchEvent(MotionEvent e){if(scale<=0)return true;int a=e.getActionMasked(),i=e.getActionIndex();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){touchDown((e.getX(i)-ox)/scale,(e.getY(i)-oy)/scale,e.getPointerId(i));performClick();}else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP)pointers.remove(e.getPointerId(i));else if(a==MotionEvent.ACTION_CANCEL)pointers.clear();else if(a==MotionEvent.ACTION_MOVE&&mode==PLAY){for(int j=0;j<e.getPointerCount();j++){int id=e.getPointerId(j);if(pointers.containsKey(id)){int old=pointers.get(id);int ctl=controlAt((e.getX(j)-ox)/scale,(e.getY(j)-oy)/scale);pointers.put(id,ctl);if(ctl!=old&&ctl==3)jumpBuffer=.16f;if(ctl!=old&&ctl==4)action();}}}invalidate();return true;}
    @Override public boolean performClick(){super.performClick();return true;}
    private int keyCode(int k){if(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_A)return 1;if(k==KeyEvent.KEYCODE_DPAD_RIGHT||k==KeyEvent.KEYCODE_D)return 2;if(k==KeyEvent.KEYCODE_SPACE||k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_W)return 3;if(k==KeyEvent.KEYCODE_E||k==KeyEvent.KEYCODE_ENTER)return 4;return 0;}
    @Override public boolean onKeyDown(int k,KeyEvent e){if(mode==PLAY){if(intro>0){intro=0;return true;}int ctl=keyCode(k);if(ctl!=0){if(keys.add(ctl)){if(ctl==3)jumpBuffer=.16f;if(ctl==4)action();}return true;}if(k>=KeyEvent.KEYCODE_1&&k<=KeyEvent.KEYCODE_3){playNote(k-KeyEvent.KEYCODE_1);return true;}if(k==KeyEvent.KEYCODE_Q){rotate(-1);return true;}if(k==KeyEvent.KEYCODE_ESCAPE){back();return true;}}else if(k==KeyEvent.KEYCODE_ENTER&&mode==MENU){begin(!hasSave);return true;}else if(k==KeyEvent.KEYCODE_ESCAPE){return back();}return super.onKeyDown(k,e);}
    @Override public boolean onKeyUp(int k,KeyEvent e){int ctl=keyCode(k);if(ctl!=0){keys.remove(ctl);return true;}return super.onKeyUp(k,e);}
}
