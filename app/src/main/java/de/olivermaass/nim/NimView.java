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

/** A self-contained, native Canvas game. Painted artwork, transparent character sprites and native dynamic effects. */
public final class NimView extends View {
    private static final float W=960,H=540, WORLD=1440, FLOOR=408;
    private static final int CREAM=0xffffedc4, GOLD=0xffffce83, INK=0xff101923;
    private final Paint p=new Paint(3); private final Paint artPaint=new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG); private final RectF artRect=new RectF(); private final Bitmap[] forestArt=new Bitmap[5]; private final Bitmap nimArt,nimBlink,friendArt,friendBlink,rockArt,footA,footB; private final Bitmap[] mushroomArt=new Bitmap[3]; private float sceneScale=1,viewWidth=W,uiExtra=0; private final Path path=new Path();
    private final SharedPreferences store; private PuzzleState puzzle; private MemoryBook memories;
    private final LivingForest living=new LivingForest(); private float playfulness=0;
    private final HashMap<Integer,Integer> pointers=new HashMap<>();
    private final HashSet<Integer> keys=new HashSet<>();
    private final float[] stars=new float[180], grass=new float[430], trees=new float[90];
    private final MediaPlayer music; private final SoundPool sounds; private final int[] notes=new int[3];
    private final int successSound,forestHello; private float helloCooldown=0; private boolean audio=true,active=true,closed=false;
    private static final int MENU=0,PLAY=1,PAUSE=2,END=3,JOURNAL=4;
    private int mode=MENU,room=0,face=1, demoStep=-1, hint=0; private boolean hasSave=false;
    private float scale=1,ox=0,oy=0,x=115,y=FLOOR,vy=0,cam=0,lx=155,ly=300,time=0,idle=0;
    private float demoTimer=0, noteFlash=0, success=0, hold=0, notice=0, gateCooldown=0, jumpBuffer=0,coyote=0,intro=0;
    private int flashNote=-1; private String message=""; private long last=0;
    private boolean grounded=true,metPuzzle=false;
    private float transition=0,landPulse=0,walkBlend=0,trailClock=0,friendReveal=0;
    private float seedGrowth=0; private final float[] flyBlend=new float[3];
    private int trailHead=0; private final float[] trailX=new float[12],trailY=new float[12];
    private static final Typeface SERIF=Typeface.create("serif",Typeface.NORMAL),SERIF_BOLD=Typeface.create("serif",Typeface.BOLD),SANS=Typeface.create("sans-serif",Typeface.NORMAL),SANS_BOLD=Typeface.create("sans-serif",Typeface.BOLD);
    private final int[] mushroomColors={0xfff4bd86,0xff85c9c4,0xffb5a4df};
    public NimView(Context ctx){
        super(ctx); forestArt[0]=loadArt(ctx,"forest.jpg");forestArt[1]=loadArt(ctx,"ruins.jpg");forestArt[2]=loadArt(ctx,"waterfall.jpg");forestArt[3]=loadArt(ctx,"seed_grove.jpg");forestArt[4]=loadArt(ctx,"firefly_grove.jpg");nimArt=loadArt(ctx,"nim_body.png");nimBlink=loadArt(ctx,"nim_blink.png");friendArt=loadArt(ctx,"friend.png");friendBlink=loadArt(ctx,"friend_blink.png");rockArt=loadArt(ctx,"rock.png");footA=loadArt(ctx,"nim_foot_a.png");footB=loadArt(ctx,"nim_foot_b.png");for(int i=0;i<3;i++)mushroomArt[i]=loadArt(ctx,"mushroom"+i+".png"); setFocusable(true);setFocusableInTouchMode(true);requestFocus();
        store=ctx.getSharedPreferences("nim_save_v1",Context.MODE_PRIVATE);audio=store.getBoolean("audio",true);hasSave=store.getBoolean("hasSave",false);
        puzzle=new PuzzleState(store.getInt("mask",0)); memories=new MemoryBook(store.getInt("memories",0)); room=clampRoom(store.getInt("room",0));
        living.enter(0); Random r=new Random(84127); for(int i=0;i<stars.length;i++)stars[i]=r.nextFloat();for(int i=0;i<grass.length;i++)grass[i]=r.nextFloat();for(int i=0;i<trees.length;i++)trees[i]=r.nextFloat();
        AudioAttributes attrs=new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build();
        sounds=new SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build();
        notes[0]=sounds.load(ctx,R.raw.note_low,1);notes[1]=sounds.load(ctx,R.raw.note_mid,1);notes[2]=sounds.load(ctx,R.raw.note_high,1);successSound=sounds.load(ctx,R.raw.spark,1);forestHello=sounds.load(ctx,R.raw.forest_hello,1);
        music=MediaPlayer.create(ctx,R.raw.forest_music);if(music!=null){music.setLooping(true);music.setVolume(.48f,.48f);}
        setContentDescription("NIM – Die verlorenen Mondfunken. Interaktives Märchen.");
    }
    private static Bitmap loadArt(Context ctx,String name){try(java.io.InputStream in=ctx.getAssets().open("art/"+name)){Bitmap b=BitmapFactory.decodeStream(in);if(b==null)throw new IllegalStateException("Invalid artwork: "+name);return b;}catch(java.io.IOException e){throw new IllegalStateException("Missing artwork: "+name,e);}}
    private void art(Canvas c,Bitmap b,float l,float t,float r,float bottom){artRect.set(l,t,r,bottom);c.drawBitmap(b,null,artRect,artPaint);}
    private int clampRoom(int r){r=Math.max(0,Math.min(PuzzleState.COUNT,r));while(r>0&&!puzzle.accessible(r))r--;return r;}
    private void save(){ if(!hasSave)return;store.edit().putBoolean("hasSave",true).putInt("mask",puzzle.mask()).putInt("room",room).putInt("memories",memories.mask()).putBoolean("audio",audio).apply(); }
    private void sound(int id){if(audio&&active&&!closed)sounds.play(id,.7f,.7f,1,0,1);}
    private void syncMusic(){if(music==null||closed)return;try{if(active&&audio) {if(!music.isPlaying())music.start();}else if(music.isPlaying())music.pause();}catch(IllegalStateException ignored){}}
    public void suspend(){active=false; pointers.clear();keys.clear();hold=0;if(mode==PLAY)mode=PAUSE;save();syncMusic();}
    public void resume(){active=true;last=0;syncMusic();invalidate();}
    public void close(){closed=true;if(music!=null)music.release();sounds.release();}
    public boolean back(){if(mode==PLAY){mode=PAUSE;save();pointers.clear();keys.clear();}else if(mode==PAUSE){mode=PLAY;}else if(mode==END||mode==JOURNAL){mode=MENU;}else return false;invalidate();return true;}
    private void begin(boolean fresh){if(fresh){puzzle=new PuzzleState(0);memories=new MemoryBook(0);room=0;}else room=clampRoom(room);hasSave=true;enter(room);mode=room==PuzzleState.COUNT?END:PLAY;intro=fresh?6.4f:0;save();}
    private void enter(int next){intro=0;room=next;puzzle.reset(next);seedGrowth=puzzle.solved(3)?1:0;for(int i=0;i<3;i++)flyBlend[i]=puzzle.solved(4)?1:0;living.enter(next);playfulness=0;helloCooldown=0;transition=.7f;metPuzzle=false;landPulse=0;walkBlend=0;friendReveal=next==2&&puzzle.solved(2)?1:0;trailClock=0;trailHead=0;x=115;y=ground(x);vy=0;grounded=true;jumpBuffer=0;coyote=0;cam=0;lx=x+55;ly=y-112;for(int i=0;i<trailX.length;i++){trailX[i]=lx;trailY[i]=ly;}idle=0;demoStep=-1;demoTimer=0;noteFlash=0;success=0;hold=0;hint=0;notice=0;gateCooldown=0;pointers.clear();keys.clear();save();}
    private void toggleAudio(){audio=!audio;store.edit().putBoolean("audio",audio).apply();syncMusic();}
    private void newGame(){if(!hasSave){begin(true);return;}new AlertDialog.Builder(getContext()).setTitle("Ein neuer Traum?").setMessage("Der bisherige Spielstand wird ersetzt.").setNegativeButton("Abbrechen",null).setPositiveButton("Neu beginnen",(d,w)->begin(true)).show();}
    private static float clamp(float a,float lo,float hi){return Math.max(lo,Math.min(hi,a));}
    private static float sin(float a){return (float)Math.sin(a);} private static float cos(float a){return (float)Math.cos(a);}
    private static int mix(int a,int b,float f){f=clamp(f,0,1);return Color.rgb((int)(Color.red(a)+(Color.red(b)-Color.red(a))*f),(int)(Color.green(a)+(Color.green(b)-Color.green(a))*f),(int)(Color.blue(a)+(Color.blue(b)-Color.blue(a))*f));}
    private float ground(float xx){return SceneLayout.ground(xx);}
    private float target(){return room==3?puzzle.seedTarget():room==4?puzzle.flyTarget(x):700;}
    private boolean near(){return Math.abs(x-target())<(room>=3?100:235);}
    private boolean held(int code){return pointers.containsValue(code)||keys.contains(code);}
    private void showMessage(String m){message=m;notice=3.0f;}
    private void award(){success=2.5f;hold=0;demoStep=-1;noteFlash=0;hint=0;sound(successSound);save();showMessage("Ein Mondfunke ist zurück!");}
    private void playNote(int n){if(!near()||room!=0||puzzle.solved(0)||demoStep>=0)return;flashNote=n;noteFlash=.42f;sound(notes[n]);if(puzzle.note(n))award();}
    private void replay(){if(room==0&&!puzzle.solved(0)&&near()){puzzle.reset(0);demoStep=0;demoTimer=.82f;flashNote=PuzzleState.melodyAt(0);noteFlash=.48f;sound(notes[flashNote]);}}
    private void rotate(int d){if(room==1&&near()&&!puzzle.solved(1)){puzzle.rotate(d);sound(notes[1]);if(puzzle.align())award();}}
    private void action(){
        if(memories.discover(room,x,grounded)){sound(forestHello);save();showMessage("Eine Erinnerung für dein Märchenbuch!");return;}
        if(puzzle.solved(room))return;
        if(room==3){int before=puzzle.seedStage();if(puzzle.seedAction(x,grounded))award();else if(puzzle.seedStage()!=before){sound(forestHello);showMessage(puzzle.seedStage()==1?"NIM trägt den kleinen Samen.":puzzle.seedStage()==2?"Der Samen braucht einen Tropfen Wasser.":"Bring das Wasser zum Samen zurück.");}else showMessage("Lumi zeigt dir den Weg.");return;}
        if(room==4){if(puzzle.releaseFlies(x,grounded))award();else showMessage(puzzle.flies()==7?"Bring sie zur Laterne.":"Bleib ruhig bei einem Glühwürmchen.");return;}
        if(!near()){showMessage("Lumi zeigt dir den Weg.");return;}if(room==0)replay();else if(room==1)rotate(1);
    }
    private void update(float dt){time+=dt;transition=Math.max(0,transition-dt);if(mode!=PLAY)return;if(intro>0){intro=Math.max(0,intro-dt);return;}
        helloCooldown=Math.max(0,helloCooldown-dt);success=Math.max(0,success-dt);noteFlash=Math.max(0,noteFlash-dt);notice=Math.max(0,notice-dt);gateCooldown=Math.max(0,gateCooldown-dt);
        if(demoStep>=0){demoTimer-=dt;if(demoTimer<=0){demoStep++;if(demoStep>=PuzzleState.melodyLength()){demoStep=-1;}else{demoTimer=.82f;flashNote=PuzzleState.melodyAt(demoStep);noteFlash=.48f;sound(notes[flashNote]);}}}
        float move=(held(2)?1:0)-(held(1)?1:0);if(move!=0){face=move>0?1:-1;idle=0;}else idle+=dt;walkBlend+=(Math.abs(move)-walkBlend)*Math.min(1,dt*10);landPulse=Math.max(0,landPulse-dt*3.8f);
        if(grounded)coyote=.13f;else coyote=Math.max(0,coyote-dt);jumpBuffer=Math.max(0,jumpBuffer-dt);
        if(jumpBuffer>0&&coyote>0){vy=-435;grounded=false;coyote=0;jumpBuffer=0;}
        x=clamp(x+move*235*dt,35,WORLD-38);float floor=ground(x);if(grounded&&vy>=0){y=floor;}else{vy+=1050*dt;y+=vy*dt;if(y>=floor){if(vy>125)landPulse=1;y=floor;vy=0;grounded=true;}}
        if(x>WORLD-100){if(puzzle.canAdvance(room)){int next=room+1;enter(next);if(next==PuzzleState.COUNT){mode=END;sound(successSound);}return;}x=WORLD-100;if(grounded)y=ground(x);if(gateCooldown==0){showMessage("Hier fehlt noch ein Mondfunke.");gateCooldown=3;}}
        cam+=(clamp(x-viewWidth*.43f,0,Math.max(0,WORLD-viewWidth))-cam)*Math.min(1,dt*4.5f);
        if(room==4&&!puzzle.solved(4)){int before=puzzle.flies();puzzle.calmFlies(dt,x,grounded,move!=0);if(before!=puzzle.flies()){sound(forestHello);showMessage(puzzle.flies()==7?"Alle sind da! Zur Laterne.":"Ein kleines Licht folgt dir!");}}
        if(!metPuzzle&&near()){metPuzzle=true;if(room==0&&!puzzle.solved(0))replay();}
        float tx=x+face*58,ty=y-105+sin(time*2.7f)*12;
        if(!puzzle.solved(room)&&Math.abs(x-target())<320&&idle>1.3f){tx=target()+cos(time*1.1f)*40;ty=ground(target())-94+sin(time*1.8f)*15;}
        if(room>=3&&!puzzle.solved(room)){tx=x+clamp(target()-x,-125,125);ty=ground(tx)-102+sin(time*2)*8;}
        if(room==2&&near()&&held(4)&&!puzzle.solved(2)){tx=786;ty=285;hold+=dt;if(hold>=1.15f){hold=0;if(puzzle.comfort())award();else sound(notes[puzzle.courage()%3]);}}else hold=0;
        // Optional interactions never override a puzzle demonstration or the comfort action.
        boolean freePlay=(room<3&&!near()||puzzle.solved(room))&&demoStep<0&&!held(4)&&grounded&&idle>2.3f;
        playfulness+=( (freePlay?1:0)-playfulness)*Math.min(1,dt*3);
        if(freePlay){
            int plant=living.curiousPlant(x);
            if(plant>=0&&idle%9<5.5f){tx=living.plantX(plant)+cos(time*2.1f)*19;ty=ground(living.plantX(plant))-52+sin(time*2.1f)*12;}
            else {tx=x+sin(time*1.7f)*45;ty=y-110+cos(time*1.7f)*21;}
        }
        if(idle>9&&near()&&!puzzle.solved(room))hint=1;
        lx+=(tx-lx)*Math.min(1,dt*3.4f);ly+=(ty-ly)*Math.min(1,dt*3.4f);
        trailClock+=dt;if(trailClock>=.045f){trailClock=0;trailHead=(trailHead+1)%trailX.length;trailX[trailHead]=lx;trailY[trailHead]=ly;}
        float revealTarget=room==2?(puzzle.solved(2)?1:puzzle.courage()/3f+(held(4)&&near()?hold/3.45f:0)):0;
        friendReveal+=(clamp(revealTarget,0,1)-friendReveal)*Math.min(1,dt*4);
        if(room==3&&puzzle.solved(3))seedGrowth=Math.min(1,seedGrowth+dt*.65f);
        if(room==4)for(int i=0;i<3;i++)if((puzzle.flies()&(1<<i))!=0)flyBlend[i]=Math.min(1,flyBlend[i]+dt*1.6f);else flyBlend[i]=0;
        living.update(dt,x,y,lx,ly,move!=0,grounded);
    }
    @Override protected void onDraw(Canvas c){super.onDraw(c);long now=SystemClock.uptimeMillis();float dt=last==0?0:Math.min(.045f,(now-last)/1000f);last=now;
        if(getWidth()<=0||getHeight()<=0)return;
        sceneScale=Math.max(getHeight()/H,getWidth()/WORLD);viewWidth=getWidth()/sceneScale;
        scale=Math.min(getWidth()/W,getHeight()/H);ox=(getWidth()-W*scale)/2;oy=(getHeight()-H*scale)/2;uiExtra=SceneLayout.extra(getWidth()/scale);
        if(active&&!closed)update(dt);cam=clamp(cam,0,Math.max(0,WORLD-viewWidth));
        c.drawColor(0xff08151d);c.save();c.scale(sceneScale,sceneScale);c.clipRect(0,0,viewWidth,H);
        int scene=(mode==MENU||mode==JOURNAL)?0:room;float camera=(mode==MENU||mode==JOURNAL)?0:cam;
        landscape(c,scene,camera);c.save();c.translate(-camera,0);drawScene(c,scene);
        if(mode==MENU||mode==JOURNAL){drawNim(c,285,ground(285),1,false,0);drawLumi(c,365,286,1);}else if(mode==END){drawNim(c,650,ground(650),1,false,0);drawLumi(c,716,265,1);}else{drawNim(c,x,y,face,Math.abs((held(2)?1:0)-(held(1)?1:0))>0&&mode==PLAY,idle);drawTrail(c);drawLumi(c,lx,ly,room==2&&held(4)&&near()?1.6f:1);}c.restore();foreground(c,camera);c.restore();
        c.save();c.translate(ox,oy);c.scale(scale,scale);
        if(mode==MENU)menu(c);else if(mode==JOURNAL)journal(c);else if(mode==END)ending(c);else{hud(c);if(mode==PAUSE)pause(c);else if(intro>0)introScene(c);}c.restore();if(transition>0){color(((int)(150*transition/.7f)<<24)|0x08151d);c.drawRect(0,0,getWidth(),getHeight(),p);}if(active&&!closed)postInvalidateOnAnimation();
    }
    private void color(int c){p.reset();p.setAntiAlias(true);p.setColor(c);}
    private void rect(Canvas c,float l,float t,float r,float b,int v){color(v);c.drawRect(l,t,r,b,p);}
    private void oval(Canvas c,float l,float t,float r,float b,int v){color(v);c.drawOval(l,t,r,b,p);}
    private void circle(Canvas c,float a,float b,float r,int v){color(v);c.drawCircle(a,b,r,p);}
    private void round(Canvas c,float l,float t,float r,float b,float rad,int v){color(v);c.drawRoundRect(l,t,r,b,rad,rad,p);}
    private void line(Canvas c,float x1,float y1,float x2,float y2,float stroke,int v){color(v);p.setStrokeWidth(stroke);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x1,y1,x2,y2,p);}
    private void shape(Canvas c,int v){color(v);c.drawPath(path,p);}
    private void text(Canvas c,String s,float x,float y,float size,int v,boolean bold,boolean center){color(v);p.setTypeface(bold?SANS_BOLD:SANS);p.setTextSize(size);p.setTextAlign(center?Paint.Align.CENTER:Paint.Align.LEFT);c.drawText(s,x,y,p);}
    private void serif(Canvas c,String s,float x,float y,float size,int v){color(v);p.setTypeface(SERIF);p.setTextSize(size);p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
    private void glow(Canvas c,float x,float y,float radius,int rgb,int a){color(0xffffffff);p.setShader(new RadialGradient(x,y,radius,new int[]{(a<<24)|(rgb&0xffffff),((a/3)<<24)|(rgb&0xffffff),rgb&0xffffff},new float[]{0,.38f,1},Shader.TileMode.CLAMP));c.drawCircle(x,y,radius,p);p.setShader(null);}
    private void landscape(Canvas c,int s,float camera){
        art(c,forestArt[Math.min(s,4)],-camera,0,WORLD-camera,H);
        // Gentle moving atmospheric layer over the painted environment.
        for(int i=0;i<5;i++){float xx=(i*330-camera*.65f+sin(time*.12f+i)*40+1800)%1800-200;glow(c,xx,290+i%2*45,210,0xff86d3db,14);}
        if(s==1)rect(c,0,0,viewWidth,H,0x091f183a);
        if(s==2||s==4||s==5){ // Subtle cool reflected light in the waterfall clearing.
            glow(c,800-camera,290,158,0xff8cdbed,(int)(18+7*sin(time*.95f)));
        }
        float px=((mode==MENU||mode==JOURNAL)?365:mode==END?716:lx)-camera,py=(mode==MENU||mode==JOURNAL)?286:mode==END?265:ly;
        glow(c,px,py,155,GOLD,53);glow(c,px,ground(px+camera)-7,105,0xffffbf63,45);
    }
    private void tree(Canvas c,float x,float y,float h,int v,int layer){c.save();c.translate(x,y);float w=h*.09f;path.reset();path.moveTo(-w*2,8);path.cubicTo(-w,-25,w*.2f,-h*.6f,-w*.5f,-h);path.cubicTo(w*1.5f,-h*.9f,w*.7f,-h*.35f,w*2,6);path.close();shape(c,v);for(int i=0;i<3;i++){float yy=-h*(.45f+i*.17f),sign=i%2==0?1:-1;path.reset();path.moveTo(0,yy+12);path.quadTo(sign*h*.16f,yy-5,sign*h*.30f,yy-h*.27f);path.quadTo(sign*h*.15f,yy-h*.08f,0,yy+2);path.close();shape(c,v);}if(layer<2){oval(c,-h*.30f,-h*1.08f,h*.28f,-h*.66f,v);oval(c,-h*.43f,-h*.86f,h*.01f,-h*.60f,v);oval(c,-h*.04f,-h*.94f,h*.40f,-h*.63f,v);}c.restore();}
    private void terrain(Canvas c){path.reset();path.moveTo(-20,H);path.lineTo(-20,ground(-20));for(int i=0;i<=WORLD+30;i+=12)path.lineTo(i,ground(i));path.lineTo(WORLD+30,H);path.close();shape(c,0xff111e29);for(int i=0;i<grass.length;i++){float xx=i*3.4f,yy=ground(xx)+2,h=5+grass[i]*17;int v=i%5==0?0xff547a73:0xff243f44;path.reset();path.moveTo(xx-2,yy);path.quadTo(xx-4+sin(time*1.3f+i)*3,yy-h*.45f,xx+sin(i)*8,yy-h);path.quadTo(xx+3,yy-h*.4f,xx+2,yy);path.close();shape(c,v);}}
    private void plant(Canvas c,float x,float y,float h,int seed){float sway=sin(time*1.2f+seed)*4;int v=0xff2e5354;line(c,x,y,x+sway,y-h,3,v);for(int i=0;i<3;i++){float yy=y-h*.25f-i*h*.23f,sign=i%2==0?1:-1;path.reset();path.moveTo(x,yy);path.quadTo(x+sign*17,yy-23,x+sign*25,yy-20);path.quadTo(x+sign*24,yy-2,x,yy);shape(c,v);}float d=(float)Math.hypot(lx-x,ly-(y-h));int bloom=mix(0xff6a9690,CREAM,clamp(1-d/150,0,1));circle(c,x+sway,y-h,4,bloom);if(d<115)glow(c,x+sway,y-h,24,GOLD,30);}
    private void drawScene(Canvas c,int s){for(int i=0;i<18;i++){float xx=48+i*79+trees[i]*24;float yy=ground(xx)-4;float d=(float)Math.hypot(lx-xx,ly-yy);if(d<160){glow(c,xx,yy,27,GOLD,(int)(25*(1-d/160)));}}
        for(int i=0;i<24;i++){float xx=70+i*59+sin(time*.55f+i)*16,yy=275+sin(i*1.77f+time*.6f)*56;float alpha=.5f+.5f*sin(time*1.3f+i*2);glow(c,xx,yy,12,GOLD,(int)(25+30*alpha));circle(c,xx,yy,1.5f,((int)(100+alpha*130)<<24)|0xffe2a8);}
        if(s<PuzzleState.COUNT&&mode!=MENU&&mode!=JOURNAL&&mode!=END){drawLivingForest(c,s);drawMemory(c,s);}
        if(s==0)drawMushrooms(c);else if(s==1)drawShadow(c);else if(s==2)drawCreature(c);else if(s==3)drawSeedStory(c);else if(s==4)drawFireflyStory(c);else drawMoonTree(c);
        if(s<PuzzleState.COUNT){drawGate(c,s);if(puzzle.solved(s)){float sy=224+sin(time*2)*6;float sx=s==3?810:s==4?PuzzleState.LANTERN_X:700;glow(c,sx,sy,45,GOLD,120);diamond(c,sx,sy,10,GOLD);}}
        if(s<3&&mode==PLAY&&near()&&hint>0&&!puzzle.solved(s)){float hx=s==0?605+PuzzleState.melodyAt(Math.min(puzzle.notes(),PuzzleState.melodyLength()-1))*95:s==1?700:758;float hy=s==0?ground(hx)-118:s==1?153:ground(hx)-235;float pulse=sin(time*3)*5;glow(c,hx,hy+pulse,27,GOLD,95);diamond(c,hx,hy+pulse,6,GOLD);}
        if(success>0&&s<PuzzleState.COUNT){for(int i=0;i<18;i++){float a=i*6.283f/18,r=(2.5f-success)*45+20;diamond(c,(s>=3?x:700)+cos(a)*r,240+sin(a)*r,2+success*.7f,CREAM);}}
    }
    /** Small-scale decorative encounters, rendered independently from the painted backdrop. */
    private void drawLivingForest(Canvas c,int scene){
        for(int i=0;i<LivingForest.PLANTS;i++){
            float xx=living.plantX(i), yy=ground(xx),b=living.bloom(i),pulse=living.pulse(i);
            if(xx<cam-55||xx>cam+viewWidth+55)continue;
            float h=24+i%3*6,sway=sin(time*1.5f+i)*3+(x<xx?1:-1)*pulse*5;
            c.save();c.translate(xx,yy);c.rotate(sway*.9f);
            int stem=mix(0xff426b54,0xff94ab64,b*.55f);
            path.reset();path.moveTo(0,0);path.quadTo(-5,-h*.5f,1,-h);color(stem);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.2f);c.drawPath(path,p);
            for(int j=0;j<2;j++){float sign=j==0?-1:1,base=-7-j*9;path.reset();path.moveTo(0,base);path.quadTo(sign*8,base-12,sign*15,base-10);path.quadTo(sign*9,base+2,0,base);path.close();shape(c,mix(0xff345644,0xff839c58,b*.6f));}
            int petal=scene==1?0xffc7b5ee:scene==2?0xffa4dce4:0xffffdc8f;
            if(b>.05f)glow(c,1,-h,20+15*b,petal,(int)(70*b));
            for(int j=0;j<5;j++){c.save();c.rotate(j*72+sin(time+i)*4,1,-h);float spread=3+5*b;oval(c,-2.5f,-h-spread-5,4.5f,-h+1,mix(0xff687f75,petal,.45f+.55f*b));c.restore();}
            circle(c,1,-h,2.4f,mix(0xff9f9e71,CREAM,b));c.restore();
            if(pulse>.03f)for(int j=0;j<5;j++){float age=1-pulse;float px=xx+cos(j*1.6f)*age*25,py=yy-h-age*35+sin(j*3)*6;diamond(c,px,py,1.3f+pulse,((int)(210*pulse)<<24)|(petal&0xffffff));}
        }
        for(int i=0;i<LivingForest.CREATURES;i++){
            float xx=living.creatureX(i),yy=ground(xx),trust=living.trust(i),greet=living.greet(i);
            if(xx<cam-50||xx>cam+viewWidth+50)continue;
            float hop=Math.abs(sin(living.clock()*3.2f+i*2))*(trust>.5f?2:6)+greet*3;
            oval(c,xx-17,yy-2,xx+17,yy+4,0x77071015);c.save();c.translate(xx,yy-hop);c.scale(x<xx?-1:1,1);
            int fur=scene==1?0xff52616d:scene==2?0xff456e6a:0xff556d4e;
            // Rounded moss-mice: leaf ears, softly shaded body and tiny eyes.
            for(int side=-1;side<=1;side+=2){c.save();c.rotate(side*(23+sin(time*2+i)*6),side*8,-23);oval(c,side*8-5,-39,side*8+5,-20,0xff2e4943);oval(c,side*8-2.5f,-35,side*8+2.5f,-24,0xff9caa72);c.restore();}
            color(fur);p.setShader(new RadialGradient(-5,-20,31,new int[]{mix(fur,0xffa6bd89,.52f),fur,0xff182f33},null,Shader.TileMode.CLAMP));c.drawOval(-17,-31,17,0,p);p.setShader(null);
            oval(c,-10,-14,10,-1,0x335ed1b0);
            boolean blink=(time+i*1.9f)%4.4f>4.22f;
            for(int side=-1;side<=1;side+=2){float ex=side*6+3;if(blink)line(c,ex-2,-20,ex+2,-20,1.2f,CREAM);else{circle(c,ex,-20,3.2f,CREAM);circle(c,ex+1,-20,1.4f,INK);}}
            circle(c,5,-14,1.7f,0xffc19b7c);oval(c,-11,-4,-3,2,0xff283c36);oval(c,6,-4,14,2,0xff283c36);
            if(trust>.6f||greet>.1f){float py=-45-sin(time*3)*3;glow(c,0,py,12,GOLD,45);diamond(c,0,py,3.2f,CREAM);}c.restore();
        }
    }
    private void diamond(Canvas c,float x,float y,float r,int v){path.reset();path.moveTo(x,y-r);path.lineTo(x+r*.60f,y);path.lineTo(x,y+r);path.lineTo(x-r*.60f,y);path.close();shape(c,v);}
    private void drawGate(Canvas c,int scene){float gx=1330,gy=ground(gx);boolean open=puzzle.solved(scene);int col=0xff29444a;glow(c,gx,gy-110,135,open?GOLD:0xff7da7a4,open?95:22);path.reset();path.moveTo(gx-64,gy);path.cubicTo(gx-80,gy-135,gx-50,gy-190,gx,gy-196);path.cubicTo(gx+55,gy-191,gx+80,gy-120,gx+64,gy);path.lineTo(gx+40,gy);path.cubicTo(gx+45,gy-120,gx+30,gy-164,gx,gy-166);path.cubicTo(gx-30,gy-163,gx-45,gy-120,gx-40,gy);path.close();color(col);p.setShader(new LinearGradient(gx-75,gy-170,gx+65,gy,new int[]{0xff60766a,0xff253b40,0xff101f27},null,Shader.TileMode.CLAMP));c.drawPath(path,p);p.setShader(null);
        for(int i=0;i<8;i++){float a=(float)Math.PI*i/7;float xx=gx+cos(a)*59, yy=gy-88-sin(a)*99;glow(c,xx,yy,12,open?GOLD:0xff739b8d,open?60:14);}
        if(!open){round(c,gx-40,gy-145,gx+40,gy,34,0xff182632);for(int i=0;i<5;i++)line(c,gx-30+i*15,gy-132,gx-30+i*15,gy,3,0xff486466);diamond(c,gx,gy-80,11,0xff88a2a0);}else{glow(c,gx,gy-90,110,GOLD,75);for(int i=0;i<5;i++)diamond(c,gx-26+i*13,gy-60+sin(time*2+i)*18,3,GOLD);}
    }
    private void drawMushrooms(Canvas c){
        for(int i=0;i<3;i++){float xx=605+i*95,yy=ground(xx),h=91+i%2*13;boolean lit=flashNote==i&&noteFlash>0;int col=mushroomColors[i];glow(c,xx,yy-h*.70f,lit?95:52,col,lit?180:60);art(c,mushroomArt[i],xx-43,yy-h,xx+43,yy+1);if(lit)glow(c,xx,yy-h*.70f,38,col,100);circle(c,xx,yy-h*.76f,11,0xdffff0ce);symbol(c,xx,yy-h*.76f,i,7);}
        // Four visual beats remain visible for children who cannot hear the music.
        for(int i=0;i<PuzzleState.melodyLength();i++){float xx=646+i*36;int mc=mushroomColors[PuzzleState.melodyAt(i)];if(i<puzzle.notes()||demoStep==i)glow(c,xx,255,24,mc,125);circle(c,xx,255,10,mc);symbol(c,xx,255,PuzzleState.melodyAt(i),5);if(i<puzzle.notes())circle(c,xx,269,2.5f,CREAM);}
        if(near()&&!puzzle.solved(0)){if(hint==1||demoStep>=0)glow(c,700,253,85,GOLD,30);}
    }
    private void bird(Canvas c,float x,float y,float angle,float sc,int col){c.save();c.translate(x,y);c.rotate(angle);c.scale(sc,sc);path.reset();path.moveTo(-45,4);path.cubicTo(-28,-2,-18,-16,-7,-13);path.cubicTo(-13,-49,17,-50,20,-7);path.cubicTo(32,-9,39,-4,45,2);path.lineTo(34,8);path.quadTo(13,28,-7,15);path.lineTo(-37,22);path.lineTo(-27,9);path.close();shape(c,col);c.restore();}
    private void symbol(Canvas c,float x,float y,int i,float r){
        if(i==0){circle(c,x,y,r*.54f,INK);}else if(i==1){circle(c,x-r*.6f,y,r*.4f,INK);circle(c,x+r*.6f,y,r*.4f,INK);}else{path.reset();path.moveTo(x,y-r*.8f);path.lineTo(x+r*.75f,y+r*.65f);path.lineTo(x-r*.75f,y+r*.65f);path.close();shape(c,INK);}
    }
    private void introScene(Canvas c){
        float t=6.4f-intro;rect(c,-uiExtra,0,W+uiExtra,H,0xe0122535);glow(c,480,200,215,GOLD,72);
        float shake=t>1.3f&&t<2.1f?sin(t*43)*8:0;
        circle(c,480+shake,200,85,0xfff0dfb5);oval(c,443+shake,174,455+shake,189,INK);oval(c,505+shake,174,517+shake,189,INK);
        if(t>1.3f&&t<2.1f)oval(c,464+shake,206,496+shake,237,0xff8d7965);else{color(0xff9f8a70);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawArc(460,195,500,219,0,180,false,p);}
        if(t>1.7f){for(int i=0;i<PuzzleState.COUNT;i++){float u=clamp((t-1.7f)*.34f,0,1);float xx=480+(i-2)*125*u+sin(t*3+i)*8, yy=200+u*(105+i*17);glow(c,xx,yy,40,GOLD,120);diamond(c,xx,yy,9,GOLD);}}
        serif(c,t<1.3f?"Eines Nachts …":t<2.5f?"HATSCHI!":"Fünf Mondfunken fallen in den Wald.",480,385,29,CREAM);
        if(t>2.5f)text(c,"NIM und Lumi machen sich auf den Weg.",480,424,19,0xffbad4cb,false,true);
        text(c,"Tippen zum Weiterträumen",480,502,15,0xffb1c6c4,false,true);
    }
    private void drawShadow(Canvas c){float gy=ground(700);
        glow(c,700,279,165,0xffecd4a0,65);
        // Moonstone medallion instead of a flat rectangular puzzle panel.
        oval(c,579,gy-19,821,gy+9,0x88101c24);art(c,rockArt,579,gy-55,821,gy+6);
        color(0xffb3bcaa);p.setShader(new RadialGradient(679,249,121,new int[]{0xffd6d5aa,0xff849e93,0xff334f55},null,Shader.TileMode.CLAMP));c.drawCircle(700,279,106,p);p.setShader(null);
        color(0xffa4b8aa);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);c.drawCircle(700,279,99,p);c.drawCircle(700,279,91,p);
        for(int i=0;i<12;i++){float a=i*6.283f/12;diamond(c,700+cos(a)*95,279+sin(a)*95,3.8f,0xffd4cda3);}
        color(0xffcbd0ba);p.setShader(new RadialGradient(685,252,95,0xfff6e4b7,0xff9aaea1,Shader.TileMode.CLAMP));c.drawCircle(700,279,79,p);p.setShader(null);bird(c,700,279,0,1.16f,0xff91a499);bird(c,700,279,(puzzle.shadow()-4)*60,1.06f,puzzle.solved(1)?0xff557c72:0xff263c47);circle(c,700,279,4,GOLD);
        line(c,625,gy,775,gy,5,0xff455f61);circle(c,700,gy-22,27,0xff172d39);circle(c,700,gy-22,21,0xffb1ab83);line(c,700,gy-22,700+cos(puzzle.shadow()*1.047f)*17,gy-22+sin(puzzle.shadow()*1.047f)*17,4,INK);
        if(hint>0&&!puzzle.solved(1))glow(c,700,279,85,GOLD,55);
    }
    private void drawCreature(Canvas c){float xx=758,gy=ground(xx);int n=puzzle.solved(2)?3:puzzle.courage();float wob=sin(time*1.6f)*2;
        glow(c,xx,gy-73,125,GOLD,18+n*18);oval(c,xx-87,gy-5,xx+87,gy+6,0x55071017);
        c.save();c.translate(xx,gy+22*(1-friendReveal));c.rotate(sin(time*1.5f)*(.7f+1.5f*(1-friendReveal)),0,-55);c.scale(1+sin(time*1.6f)*.012f,1+sin(time*1.6f)*.016f);art(c,time%5.8f>5.63f?friendBlink:friendArt,-103,-199+wob,103,0);c.restore();art(c,rockArt,xx-94,gy-67,xx+116,gy+9);
        for(int i=0;i<3;i++){float xx2=xx-38+i*38;diamond(c,xx2,gy-215,7,i<n?GOLD:0xff63817f);if(i<n)glow(c,xx2,gy-215,24,GOLD,100);}
        if(n>0){for(int i=0;i<n*3;i++){float a=time*.9f+i*2.4f;float rx=45+i*6;diamond(c,xx+cos(a)*rx,gy-125+sin(a)*35,2.4f,GOLD);}}
        if(near()&&held(4)&&!puzzle.solved(2)){color(GOLD);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3);c.drawArc(xx-112,gy-209,xx+112,gy+5,-90,360*hold/1.15f,false,p);}
    }
    private String storyInstruction(){
        if(room==3){String[] hints={"Nimm den Samen mit ✧.","Pflanze den Samen in die Erde.","Hole einen Tropfen an der Quelle.","Gieße den kleinen Samen."};return hints[Math.min(3,puzzle.seedStage())];}
        return puzzle.flies()==7?"Bring die Glühwürmchen zur Laterne. ✧":"Bleib bei den Glühwürmchen ganz ruhig stehen.";
    }
    private void drawMemory(Canvas c,int room){
        float xx=MemoryBook.x(room),yy=ground(xx)-46;boolean found=memories.found(room);
        if(found){circle(c,xx,yy,3,0xff819b87);return;}
        float visible=clamp(1-Math.abs(x-xx)/210,0,1);
        if(visible<.05f)return;glow(c,xx,yy,24,0xffb6d7f0,(int)(70*visible));
        c.save();c.rotate(-12,xx,yy);round(c,xx-12,yy-15,xx+12,yy+15,4,0xff4c6875);line(c,xx,yy-12,xx,yy+11,1.2f,CREAM);diamond(c,xx+5,yy-2,4,CREAM);c.restore();
        if(Math.abs(x-xx)<=65&&grounded)diamond(c,xx,yy-25+sin(time*3)*3,5,GOLD);
    }
    private void drawSeed(Canvas c,float xx,float yy){glow(c,xx,yy,23,GOLD,65);c.save();c.rotate(26,xx,yy);oval(c,xx-8,yy-14,xx+8,yy+14,0xffc19b58);line(c,xx,yy-9,xx,yy+10,1.4f,CREAM);c.restore();}
    private void drawDrop(Canvas c,float xx,float yy){glow(c,xx,yy,25,0xff8fe4ff,75);path.reset();path.moveTo(xx,yy-15);path.cubicTo(xx-3,yy-7,xx-13,yy+3,xx,yy+12);path.cubicTo(xx+13,yy+3,xx+3,yy-7,xx,yy-15);shape(c,0xff98e8f4);circle(c,xx-3,yy+2,3,CREAM);}
    private void drawSeedStory(Canvas c){
        int stage=puzzle.seedStage();float gy=ground(810);
        art(c,rockArt,1018,ground(1080)-47,1140,ground(1080)+5);glow(c,1080,ground(1080)-36,44,0xff76d4ed,70);
        oval(c,1048,ground(1080)-22,1112,ground(1080)-7,0xff72becd);
        drawDrop(c,1080,ground(1080)-43+sin(time*2)*4);
        oval(c,754,gy-8,866,gy+9,0xff302c27);oval(c,763,gy-8,857,gy+3,0xff77674a);
        if(stage==0)drawSeed(c,490,ground(490)-21);
        if(stage==1)drawSeed(c,x+face*27,y-42);
        if(stage==2||stage==3){drawSeed(c,810,gy-10);if(stage==3)drawDrop(c,x+face*28,y-42);}
        if(stage==4){float growth=.12f+.88f*seedGrowth; c.save();c.scale(growth,growth,810,gy);float h=115+sin(time*1.5f)*2;glow(c,810,gy-78,104,GOLD,73);line(c,810,gy,810,gy-h,7,0xff829959);
            for(int i=0;i<5;i++){float sign=i%2==0?1:-1,by=gy-15-i*15;path.reset();path.moveTo(810,by);path.quadTo(810+sign*25,by-36,810+sign*43,by-29);path.quadTo(810+sign*34,by-4,810,by);shape(c,0xffa4b86e);}
            for(int i=0;i<7;i++){float a=i*2.399f,rad=12+i*4;float bx=810+cos(a)*rad,by=gy-h+sin(a)*rad*.65f;line(c,810,gy-h+30,bx,by,3,0xff829959);oval(c,bx-19,by-13,bx+19,by+13,0xff839c58);glow(c,bx,by,17,GOLD,65);circle(c,bx,by,4,GOLD);}c.restore();
        }else{float tx=puzzle.seedTarget();glow(c,tx,ground(tx)-61,30,GOLD,55);diamond(c,tx,ground(tx)-73+sin(time*3)*5,6,CREAM);}
    }
    private void drawFireflyStory(Canvas c){
        int flies=puzzle.flies();float gx=PuzzleState.LANTERN_X,gy=ground(gx);
        line(c,gx,gy,gx,gy-132,5,0xff7c7960);round(c,gx-25,gy-132,gx+25,gy-72,12,0xff405b60);round(c,gx-18,gy-125,gx+18,gy-79,8,puzzle.solved(4)?0xffecc477:0xff819d98);
        if(puzzle.solved(4))glow(c,gx,gy-101,128,GOLD,105);
        for(int i=0;i<3;i++){boolean joined=(flies&(1<<i))!=0;float xx=PuzzleState.fireflyX(i),yy=ground(xx)-62;
            if(joined){float bx=puzzle.solved(4)?gx:lx,by=puzzle.solved(4)?gy-100:ly;float dx=bx+cos(time*2+i*2.094f)*(puzzle.solved(4)?12:34),dy=by+sin(time*2+i*2.094f)*(puzzle.solved(4)?19:23);float blend=flyBlend[i]*flyBlend[i]*(3-2*flyBlend[i]);xx+=(dx-xx)*blend;yy+=(dy-yy)*blend;}else{xx+=sin(time*1.7f+i)*12;yy+=sin(time*2+i)*9;}
            glow(c,xx,yy,28,GOLD,95);oval(c,xx-10,yy-8,xx,yy,0x88fff1c7);oval(c,xx,yy-8,xx+10,yy,0x88fff1c7);circle(c,xx,yy,5,CREAM);
            if(!joined){float tr=puzzle.trust(i);color(CREAM);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2);c.drawArc(xx-15,yy-15,xx+15,yy+15,-90,360*tr,false,p);}
        }
        if(!puzzle.solved(4)&&flies==7){diamond(c,gx,gy-152+sin(time*3)*4,7,GOLD);glow(c,gx,gy-150,33,GOLD,80);}
    }
    private void journal(Canvas c){rect(c,-uiExtra,0,W+uiExtra,H,0xc90a1b25);round(c,200,25,760,435,26,0xf0223940);serif(c,"NIMs Märchenbuch",480,63,29,CREAM);text(c,"Tippe auf einen freigeschalteten Ort, um ihn erneut zu besuchen.",480,84,12,0xffb8d0c8,false,true);
        for(int i=0;i<PuzzleState.COUNT;i++){float yy=115+i*64;boolean found=memories.found(i);diamond(c,234,yy+6,10,found?GOLD:0xff647d7d);text(c,found?MemoryBook.TITLES[i]:"Eine Erinnerung wartet im Wald",260,yy,18,found?CREAM:0xffa6b6b5,true,false);text(c,found?MemoryBook.LINES[i]:puzzle.accessible(i)&&hasSave?"Tippe hier, um den Ort zu besuchen.":"Entdecke sie, wenn du magst.",260,yy+24,14,0xffb8d0c8,false,false);}
        button(c,340,455,280,55,"Zum Hauptmenü",true);
    }
    private void drawMoonTree(Canvas c){float xx=720,gy=ground(xx);tree(c,xx,gy,220,0xff263d49,0);for(int i=0;i<12;i++){float a=i*.9f,px=xx+cos(a)*95,py=gy-170+sin(a)*70;glow(c,px,py,33,GOLD,90);diamond(c,px,py,5,GOLD);}}
    private void drawNim(Canvas c,float x,float y,int facing,boolean running,float idle){
        float g=ground(x);oval(c,x-30,g-3,x+28,g+6,0x75061015);c.save();c.translate(x,y);c.scale(facing,1);
        float motion=mode==PLAY?walkBlend:0;float bob=-Math.abs(sin(time*14))*4*motion+sin(time*2)*1.3f*(1-motion);
        c.translate(0,bob);c.rotate(running?sin(time*14)*3.2f:sin(time*1.7f)*(.8f+playfulness*4),0,-12);
        float breath=1+sin(time*2.2f)*.012f;float squash=mode==PLAY?(grounded?1-landPulse*.12f:1+clamp(-vy/1800,-.08f,.13f)):1;c.scale(1/(breath*squash),breath*squash,0,0);
        if(idle>16)c.scale(1.05f,.91f,0,0);
        float stride=sin(time*14)*26*motion;
        c.save();c.rotate(stride,-4,-15);art(c,footA,-73,-113,45,0);c.restore();
        c.save();c.rotate(-stride,17,-15);art(c,footB,-73,-113,45,0);c.restore();
        art(c,time%4.9f>4.74f?nimBlink:nimArt,-73,-113,45,0);c.restore();
    }
    private void drawTrail(Canvas c){
        for(int age=trailX.length-1;age>=1;age--){int i=(trailHead-age+trailX.length)%trailX.length;float fade=1-age/(float)trailX.length;float dx=trailX[i]-lx,dy=trailY[i]-ly;if(dx*dx+dy*dy<36)continue;circle(c,trailX[i],trailY[i],1.2f+fade*2,((int)(fade*175)<<24)|0xffd59a);}
    }
    private void drawLumi(Canvas c,float x,float y,float power){float r=12+sin(time*4)*1.2f;glow(c,x,y,126*power,GOLD,80);glow(c,x,y,48*power,CREAM,150);oval(c,x-r,y-r,x+r,y+r,0xffffe0a1);circle(c,x-3,y-3,7,0xfffff8dd);boolean blink=time%4.7f>4.52f;if(blink){line(c,x-5,y,x-2,y,1.3f,0xff796d52);line(c,x+2,y,x+5,y,1.3f,0xff796d52);}else{circle(c,x-4,y,1.6f,0xff796d52);circle(c,x+4,y,1.6f,0xff796d52);}color(0xffa67b45);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.1f);c.drawArc(x-2.5f,y+2,x+2.5f,y+5,0,180,false,p);for(int i=0;i<4;i++){float xx=x+sin(time*2+i*2)*(20+i*8),yy=y+cos(time*2+i*2)*(12+i*4);diamond(c,xx,yy,2.4f,GOLD);}}
    private void foreground(Canvas c,float camera){
        // Foreground silhouettes move faster than the painted playfield.
        for(int i=0;i<9;i++){float xx=i*190-(camera*1.22f)%190-55,yy=550,h=24+trees[i+35]*55;
            if(xx>viewWidth+80)continue;for(int j=0;j<3;j++){float dx=(j-1)*25;path.reset();path.moveTo(xx,yy);path.cubicTo(xx+dx-12,yy-h*.35f,xx+dx-20,yy-h*.82f,xx+dx-10+sin(time+i)*4,yy-h);path.cubicTo(xx+dx+12,yy-h*.65f,xx+8,yy-h*.3f,xx+5,yy);path.close();shape(c,0xb9081720);}}
        color(0xffffffff);p.setShader(new LinearGradient(0,455,0,H,0x00081118,0x99081118,Shader.TileMode.CLAMP));c.drawRect(0,455,viewWidth,H,p);p.setShader(null);
    }
    private void button(Canvas c,float x,float y,float w,float h,String label,boolean primary){round(c,x,y,x+w,y+h,Math.min(22,h/2),primary?0xffe7d5a5:0xdd20343e);text(c,label,x+w/2,y+h/2+6,19,primary?INK:CREAM,true,true);}
    private void menu(Canvas c){round(c,467,44,918,490,28,0xd9132534);serif(c,"N I M",692,132,72,CREAM);serif(c,"Die verlorenen Mondfunken",692,169,22,CREAM);line(c,582,191,802,191,1,0xff9f9e89);text(c,"Ein kleines Abenteuer in einer großen Traumwelt",692,224,14,0xffc1d0cd,false,true);
        if(hasSave){button(c,554,251,276,51,"Weiterträumen",true);button(c,554,313,276,51,"Neues Abenteuer",false);}else button(c,554,270,276,58,"Abenteuer beginnen",true);
        button(c,554,373,276,43,audio?"Musik & Klang: an":"Musik & Klang: aus",false);button(c,554,427,276,43,"Märchenbuch",false);text(c,"0.5.0",692,484,10,0xffa1b7b7,false,true);
    }
    private void hud(Canvas c){String[] names={"Das Pilzkonzert","Der verlorene Schatten","Ein scheuer Freund","Ein winziger Samen","Verirrte Glühwürmchen"};c.save();c.translate(-uiExtra,0);round(c,21,16,294,72,15,0x72081820);text(c,"FLÜSTERWALD  /  "+(room+1),39,36,11,0xffc7cebc,true,false);color(CREAM);p.setTypeface(SERIF_BOLD);p.setTextSize(20);c.drawText(names[Math.min(room,4)],39,59,p);line(c,39,68,270,68,1,0x99dbb975);c.restore();
        for(int i=0;i<PuzzleState.COUNT;i++){float xx=750+i*25+uiExtra;diamond(c,xx,41,9,puzzle.solved(i)?GOLD:0xff657d83);if(puzzle.solved(i))glow(c,xx,41,20,GOLD,70);}button(c,SceneLayout.pauseX(uiExtra),18,57,47,"Ⅱ",false);
        String instruction=room>=3&&!puzzle.solved(room)?storyInstruction():puzzle.solved(room)?"Der Weg ist frei – entdecke, was dahinter liegt.":!near()?(playfulness>.65f?"NIM und Lumi entdecken den Wald.":"Folge Lumi nach rechts."):room==0?(demoStep>=0?"Schau und hör gut zu …":"Spiele die vier Pilztöne nach."):room==1?"Drehe den Vogelschatten, bis er in die Vorlage passt.":"Halte Lumis Licht, um den kleinen Freund zu beruhigen.";
        color(CREAM);p.setTypeface(SERIF);p.setTextSize(17);float half=clamp(p.measureText(instruction)*.5f+28,132,335);round(c,480-half,82,480+half,119,18,0x90081921);color(0x88e3c58a);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(.9f);c.drawRoundRect(480-half,82,480+half,119,18,18,p);serif(c,instruction,480,106,17,CREAM);
        if(notice>0){round(c,260,133,700,168,16,0xdf273d43);text(c,message,480,156,15,GOLD,true,true);}
        control(c,SceneLayout.controlX(1,uiExtra),477,"‹",held(1));control(c,SceneLayout.controlX(2,uiExtra),477,"›",held(2));control(c,SceneLayout.controlX(3,uiExtra),477,"↑",held(3));control(c,SceneLayout.controlX(4,uiExtra),477,"✧",held(4));
        if(near()&&!puzzle.solved(room)){
            if(room==0){for(int i=0;i<3;i++){float xx=350+i*75;round(c,xx,441,xx+65,510,21,0xe5233944);circle(c,xx+32.5f,475,17,mushroomColors[i]);symbol(c,xx+32.5f,475,i,8);if(flashNote==i&&noteFlash>0)glow(c,xx+32.5f,475,32,mushroomColors[i],95);}text(c,"✧ = Vormachen",460,529,12,CREAM,false,true);}
            if(room==1){button(c,350,448,100,57,"↶",false);button(c,510,448,100,57,"↷",false);}
            if(room==2){text(c,"✧ gedrückt halten",480,485,17,CREAM,true,true);}
            if(room==3){float pulse=sin(time*3)*.5f+.5f;glow(c,SceneLayout.controlX(4,uiExtra),477,47,GOLD,(int)(25+35*pulse));}
            if(room==4&&puzzle.flies()==7){glow(c,SceneLayout.controlX(4,uiExtra),477,46,GOLD,55);}
        }
    }
    private void control(Canvas c,float x,float y,String s,boolean pressed){circle(c,x,y,38,pressed?0xcde1d6ae:0x66091620);color(0xbbe8c98e);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.3f);c.drawCircle(x,y,37,p);text(c,s,x,y+11,32,pressed?INK:CREAM,true,true);}
    private void pause(Canvas c){rect(c,-uiExtra,0,W+uiExtra,H,0x99101a24);round(c,293,85,667,460,30,0xf21e3442);serif(c,"Eine kleine Pause",480,145,30,CREAM);button(c,342,176,276,56,"Weiterträumen",true);button(c,342,248,276,52,audio?"Musik & Klang: an":"Musik & Klang: aus",false);button(c,342,316,276,52,"Rätsel neu versuchen",false);button(c,342,384,276,48,"Zum Hauptmenü",false);}
    private void ending(Canvas c){round(c,172,40,788,267,28,0xe51e3442);serif(c,"Der Wald leuchtet wieder",480,101,39,CREAM);text(c,"Fünf Mondfunken haben den Flüsterwald geweckt.",480,145,20,CREAM,false,true);text(c,"NIM und Lumi sagen Danke!",480,176,18,0xffb6d2c8,false,true);for(int i=0;i<PuzzleState.COUNT;i++){glow(c,408+i*36,221,24,GOLD,110);diamond(c,408+i*36,221,11,GOLD);}button(c,340,442,280,58,"Zum Hauptmenü",true);}
    private boolean box(float x,float y,float a,float b,float w,float h){return x>=a&&x<=a+w&&y>=b&&y<=b+h;}
    private void touchDown(float xx,float yy,int id){
        if(mode==PLAY&&intro>0){intro=0;return;}
        if(mode==MENU){if(hasSave&&box(xx,yy,554,251,276,51))begin(false);else if(hasSave&&box(xx,yy,554,313,276,51))newGame();else if(!hasSave&&box(xx,yy,554,270,276,58))begin(true);else if(box(xx,yy,554,373,276,43))toggleAudio();else if(box(xx,yy,554,427,276,43))mode=JOURNAL;return;}
        if(mode==JOURNAL){if(box(xx,yy,340,455,280,55))mode=MENU;else if(hasSave&&xx>=220&&xx<=740){int i=(int)((yy-92)/64);if(yy>=92&&i>=0&&i<PuzzleState.COUNT&&puzzle.accessible(i)){enter(i);mode=PLAY;}}return;}
        if(mode==END){if(box(xx,yy,340,442,280,58))mode=MENU;return;}
        if(mode==PAUSE){if(box(xx,yy,342,176,276,56))mode=PLAY;else if(box(xx,yy,342,248,276,52))toggleAudio();else if(box(xx,yy,342,316,276,52)){puzzle.reset(room);demoStep=-1;hold=0;hint=0;mode=PLAY;}else if(box(xx,yy,342,384,276,48)){save();mode=MENU;}return;}
        if(box(xx,yy,SceneLayout.pauseX(uiExtra),18,57,47)){mode=PAUSE;pointers.clear();keys.clear();save();return;}
        int ctl=controlAt(xx,yy);if(ctl!=0){pointers.put(id,ctl);if(ctl==3)jumpBuffer=.16f;if(ctl==4)action();return;}
        float wx=(xx*scale+ox)/sceneScale+cam,wy=(yy*scale+oy)/sceneScale;
        if(room<PuzzleState.COUNT&&Math.abs(wx-MemoryBook.x(room))<42&&Math.abs(wy-(ground(MemoryBook.x(room))-46))<55&&memories.discover(room,x,grounded)){sound(forestHello);save();showMessage("Eine Erinnerung für dein Märchenbuch!");return;}
        if(room>=3&&!puzzle.solved(room)&&Math.abs(wx-target())<75&&Math.abs(wy-(ground(target())-50))<100){action();return;}
        if(living.tap(wx,wy,x)){if(helloCooldown==0&&(!near()||puzzle.solved(room))){sound(forestHello);helloCooldown=.75f;}invalidate();return;}
        if(!near()||puzzle.solved(room))return;
        if(room==0){for(int i=0;i<3;i++)if(box(xx,yy,350+i*75,441,65,69)||box(wx,wy,560+i*95,ground(605+i*95)-115,90,120)){playNote(i);return;}}
        if(room==1){if(box(xx,yy,350,448,100,57))rotate(-1);else if(box(xx,yy,510,448,100,57)||box(wx,wy,565,174,270,230))rotate(1);}
    }
    private int controlAt(float x,float y){return SceneLayout.controlAt(x,y,uiExtra);}
    @Override public boolean onTouchEvent(MotionEvent e){if(scale<=0)return true;int a=e.getActionMasked(),i=e.getActionIndex();if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){touchDown((e.getX(i)-ox)/scale,(e.getY(i)-oy)/scale,e.getPointerId(i));performClick();}else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP)pointers.remove(e.getPointerId(i));else if(a==MotionEvent.ACTION_CANCEL)pointers.clear();else if(a==MotionEvent.ACTION_MOVE&&mode==PLAY){for(int j=0;j<e.getPointerCount();j++){int id=e.getPointerId(j);if(pointers.containsKey(id)){int old=pointers.get(id);int ctl=controlAt((e.getX(j)-ox)/scale,(e.getY(j)-oy)/scale);pointers.put(id,ctl);if(ctl!=old&&ctl==3)jumpBuffer=.16f;if(ctl!=old&&ctl==4)action();}}}invalidate();return true;}
    @Override public boolean performClick(){super.performClick();return true;}
    private int keyCode(int k){if(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_A)return 1;if(k==KeyEvent.KEYCODE_DPAD_RIGHT||k==KeyEvent.KEYCODE_D)return 2;if(k==KeyEvent.KEYCODE_SPACE||k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_W)return 3;if(k==KeyEvent.KEYCODE_E||k==KeyEvent.KEYCODE_ENTER)return 4;return 0;}
    @Override public boolean onKeyDown(int k,KeyEvent e){if(mode==PLAY){if(intro>0){intro=0;return true;}int ctl=keyCode(k);if(ctl!=0){if(keys.add(ctl)){if(ctl==3)jumpBuffer=.16f;if(ctl==4)action();}return true;}if(k>=KeyEvent.KEYCODE_1&&k<=KeyEvent.KEYCODE_3){playNote(k-KeyEvent.KEYCODE_1);return true;}if(k==KeyEvent.KEYCODE_Q){rotate(-1);return true;}if(k==KeyEvent.KEYCODE_ESCAPE){back();return true;}}else if(k==KeyEvent.KEYCODE_ENTER&&mode==MENU){begin(!hasSave);return true;}else if(k==KeyEvent.KEYCODE_ESCAPE){return back();}return super.onKeyDown(k,e);}
    @Override public boolean onKeyUp(int k,KeyEvent e){int ctl=keyCode(k);if(ctl!=0){keys.remove(ctl);return true;}return super.onKeyUp(k,e);}
}
