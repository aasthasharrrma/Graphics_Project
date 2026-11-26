package edu.utd.cs4361.lumen;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.shaders.DefaultShader;
import com.badlogic.gdx.graphics.g3d.utils.DefaultShaderProvider;
import com.badlogic.gdx.InputAdapter;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.IntSet;
import com.badlogic.gdx.utils.ScreenUtils;

/**
 * A self-contained low-poly first-person puzzle game for CS4361.
 * Geometry, materials, lighting, transforms, camera input and collision are all procedural.
 */
public final class LumenLabyrinth extends ApplicationAdapter {
    private static final float CELL = MazeLayout.CELL, EYE = 1.65f, PLAYER_RADIUS = .42f;
    /** libGDX's default shader only lights 5 point lights; the level uses 13 (exit + 7 lamps + 5 crystals). */
    private static final int MAX_POINT_LIGHTS = 16;
    private static final String[] MAP = MazeLayout.MAP;
    private static final Color[] CRYSTAL_COLORS = {
        new Color(.05f,.95f,1f,1), new Color(.2f,.5f,1f,1), new Color(.2f,1f,.67f,1),
        new Color(.82f,.25f,1f,1), new Color(1f,.25f,.73f,1)
    };
    private PerspectiveCamera camera;
    private ModelBatch models;
    private SpriteBatch hud;
    private ShapeRenderer uiShapes;
    private BitmapFont font;
    private BitmapFont titleFont;
    private BitmapFont guideFont;
    private Environment environment;
    private final Array<Model> ownedModels = new Array<>();
    private final Array<ModelInstance> world = new Array<>();
    private Model wall, floor, crystalModel, gateBar, beaconModel, torchModel, pedestalModel;
    private final Vector3 spawn = new Vector3();
    private final Vector3 exit = new Vector3();
    private final IntSet heldKeys = new IntSet();
    private final Matrix4 screenProjection = new Matrix4();
    private final Vector3 tmpForward = new Vector3(), tmpRight = new Vector3();
    private final Vector3 tmpDir = new Vector3();
    private final float[][] stars = new float[76][3];
    private float yaw = 180, pitch = 0, elapsed, pulse, banner, bestTime = -1;
    private int found;
    private boolean gateOpen, won, showHelp = true;
    private GameAudio audio;
    /** Set with -Dlumen.capture=<dir> to render a scripted screenshot tour and exit (docs/slides). */
    private final String captureDir = System.getProperty("lumen.capture");
    private int captureStep = -1, captureFrames;
    private boolean overhead;
    @Override public void create() {
        DefaultShader.Config shaderConfig = new DefaultShader.Config();
        shaderConfig.numPointLights = MAX_POINT_LIGHTS;
        models = new ModelBatch(new DefaultShaderProvider(shaderConfig)); hud = new SpriteBatch(); uiShapes = new ShapeRenderer();
        font = new BitmapFont(); font.getData().setScale(1.08f);
        titleFont = new BitmapFont(); titleFont.getData().setScale(2.5f);
        camera = new PerspectiveCamera(72, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        // libGDX leaves the near plane at 0 here, so hugging a wall could slice the box
        // open and show the corridors behind it. Keep the whole near rectangle inside the
        // player radius at any aspect ratio, so walls cannot clip at a grazing angle.
        camera.near = 0.24f;
        camera.far = 120f;
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, .28f,.31f,.44f,1));
        environment.add(new DirectionalLight().set(.48f, .55f, .82f, -1f, -1f, -.35f));
        buildAssets(); buildMaze();
        reset();
        audio = new GameAudio();
        // Event-based keys make controls reliable on macOS; polling remains a fallback below.
        Gdx.input.setInputProcessor(new InputAdapter() {
            @Override public boolean keyDown(int keycode) { heldKeys.add(keycode); return false; }
            @Override public boolean keyUp(int keycode) { heldKeys.remove(keycode); return false; }
        });
        for (int i=0; i<stars.length; i++) { stars[i][0]=(i*73%997)/997f; stars[i][1]=(i*191%991)/991f; stars[i][2]=1f+(i%3); }
        // Start with a visible cursor so the onboarding card can ask for an explicit click.
        Gdx.input.setCursorCatched(false);
    }
    private Material material(Color diffuse, Color emissive) {
        Material result = new Material(ColorAttribute.createDiffuse(diffuse));
        if (emissive != null) result.set(ColorAttribute.createEmissive(emissive));
        return result;
    }
    private void buildAssets() {
        ModelBuilder b = new ModelBuilder();
        wall = b.createBox(CELL, 3.6f, CELL, material(new Color(.10f,.18f,.34f,1), null), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(wall);
        floor = b.createBox(CELL, .16f, CELL, material(new Color(.055f,.075f,.15f,1), null), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(floor);
        crystalModel = b.createCone(.72f, 2.05f, .72f, 6, material(new Color(.06f,.8f,1f,1), new Color(.02f,.65f,1f,1)), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(crystalModel);
        gateBar = b.createBox(.2f, 3.0f, .2f, material(new Color(.34f,.05f,.44f,1), new Color(.3f,.01f,.45f,1)), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(gateBar);
        beaconModel = b.createCylinder(1.15f, 3.4f, 1.15f, 8, material(new Color(1f,.68f,.12f,1), new Color(1f,.42f,.03f,1)), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(beaconModel);
        torchModel = b.createSphere(.26f,.26f,.26f,10,10,material(new Color(.2f,.92f,1f,1),new Color(.05f,.7f,1f,1)),VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal); ownedModels.add(torchModel);
        pedestalModel = b.createCylinder(1.32f,.34f,1.32f,12,material(new Color(.09f,.2f,.36f,1),new Color(.01f,.12f,.3f,1)),VertexAttributes.Usage.Position|VertexAttributes.Usage.Normal); ownedModels.add(pedestalModel);
    }
    private float wx(int x) { return MazeLayout.worldX(x); }
    private float wz(int z) { return MazeLayout.worldZ(z); }
    private void add(Model model, float x, float y, float z) { world.add(new ModelInstance(model, x, y, z)); }
    private void buildMaze() {
        for (int z=0; z<MAP.length; z++) for (int x=0; x<MAP[z].length(); x++) {
            char tile = MAP[z].charAt(x); float px=wx(x), pz=wz(z);
            add(floor, px, -.1f, pz);
            if (tile == '#') add(wall, px, 1.7f, pz);
            if (tile == 'S') spawn.set(px,EYE,pz);
            if (tile == 'E') { exit.set(px,0,pz); add(beaconModel, px,1.7f,pz); environment.add(new PointLight().set(new Color(1f,.35f,.06f,1),px,2.5f,pz,16f)); }
        }
        // A trail of cyan lamp-orbs makes the route readable even when the player is new to the maze.
        for (int[] t : MazeLayout.TORCHES) addTorch(t[0], t[1]);
        // Gate bars are drawn straight from render() for now.
        // Five deliberately positioned landmarks create a readable route through the maze.
        for (int i = 0; i < MazeLayout.CRYSTALS.length; i++) addCrystal(MazeLayout.CRYSTALS[i][0], MazeLayout.CRYSTALS[i][1], CRYSTAL_COLORS[i]);
    }
    private void addCrystal(int x, int z, Color color) {
        Crystal c = new Crystal(wx(x), wz(z), color); crystals.add(c); add(pedestalModel,c.position.x,.17f,c.position.z); environment.add(new PointLight().set(color, c.position.x, 1.8f, c.position.z, 7f));
    }
    private void addTorch(int x, int z) {
        float px=wx(x), pz=wz(z); add(torchModel,px,2.55f,pz); environment.add(new PointLight().set(new Color(.08f,.68f,1f,1),px,2.5f,pz,11f));
    }
    private void reset() {
        camera.position.set(spawn); yaw=180; pitch=0; elapsed=0; found=0; gateOpen=false; won=false; showHelp=true;
        for (Crystal c: crystals) c.collected=false;
        updateCamera();
    }
    private void updateCamera() {
        if (overhead) { camera.direction.set(0,-1,0); camera.up.set(0,0,-1); camera.update(); return; }
        tmpDir.set(0,0,-1).rotate(Vector3.Y, yaw);
        tmpDir.y = MathUtils.sinDeg(pitch); camera.direction.set(tmpDir.nor()); camera.up.set(Vector3.Y); camera.update();
    }
    private boolean solid(float x, float z) {
        // Grid lookup lives in MazeLayout so the mapping is covered by unit tests.
        return MazeLayout.solidAt(x, z);
    }
    private void move(float dx, float dz) {
        float nx=camera.position.x+dx, nz=camera.position.z+dz;
        if (!solid(nx + Math.signum(dx)*PLAYER_RADIUS, camera.position.z)) camera.position.x=nx;
        boolean crossingLockedGate = !gateOpen && camera.position.z < exit.z-CELL*.52f && nz+PLAYER_RADIUS >= exit.z-CELL*.52f && Math.abs(camera.position.x-exit.x) < CELL*.5f;
        if (!crossingLockedGate && !solid(camera.position.x, nz + Math.signum(dz)*PLAYER_RADIUS)) camera.position.z=nz;
    }
    private void input(float dt) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.H)) showHelp=!showHelp;
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) reset();
        if (Gdx.input.isKeyJustPressed(Input.Keys.M)) audio.toggleMute();
        if (Gdx.input.isKeyJustPressed(Input.Keys.F12)) saveScreenshot(Gdx.files.local("screenshots/lumen-"+System.currentTimeMillis()+".png"));
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.input.setCursorCatched(!Gdx.input.isCursorCatched());
        // Keyboard movement must work whenever the game window is focused. Mouse capture
        // only affects mouse-look; it must never prevent WASD from reaching the player.
        if (!Gdx.input.isCursorCatched() && Gdx.input.justTouched()) Gdx.input.setCursorCatched(true);
        if (won) return;
        if (Gdx.input.isCursorCatched()) {
            yaw -= Gdx.input.getDeltaX()*.16f;
            pitch = MathUtils.clamp(pitch-Gdx.input.getDeltaY()*.12f,-72,72);
        }
        Vector3 forward = tmpForward.set(0,0,-1).rotate(Vector3.Y,yaw), right = tmpRight.set(1,0,0).rotate(Vector3.Y,yaw);
        boolean sprint = down(Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT);
        float speed=(sprint?7.5f:4.5f)*dt;
        float dx=0,dz=0;
        if(down(Input.Keys.W,Input.Keys.UP)) {dx+=forward.x*speed;dz+=forward.z*speed;}
        if(down(Input.Keys.S,Input.Keys.DOWN)) {dx-=forward.x*speed;dz-=forward.z*speed;}
        if(down(Input.Keys.A,Input.Keys.LEFT)) {dx-=right.x*speed;dz-=right.z*speed;}
        if(down(Input.Keys.D,Input.Keys.RIGHT)) {dx+=right.x*speed;dz+=right.z*speed;}
        float beforeX=camera.position.x, beforeZ=camera.position.z;
        if(dx!=0||dz!=0) move(dx,dz);
        // Footsteps follow actual movement, so walking into a wall stays silent.
        boolean moved = camera.position.x!=beforeX || camera.position.z!=beforeZ;
        audio.footsteps(moved, sprint, dt);
        updateCamera();
    }
    private boolean down(int first, int second) { return heldKeys.contains(first) || heldKeys.contains(second) || Gdx.input.isKeyPressed(first) || Gdx.input.isKeyPressed(second); }
    @Override public void render() {
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.08f); input(dt); if(!won) elapsed+=dt; pulse+=dt; if(banner>0) banner-=dt;
        for(Crystal c:crystals) {
            float dx=camera.position.x-c.position.x, dy=camera.position.y-1.25f, dz=camera.position.z-c.position.z;
            if(!c.collected && dx*dx+dy*dy+dz*dz<6.5f) { c.collected=true; audio.crystalCollected(found); found++; banner=1.4f; }
        }
        if(found==crystals.size && !gateOpen) { gateOpen=true; audio.gateOpened(); }
        float ex=camera.position.x-exit.x, ey=camera.position.y, ez=camera.position.z-exit.z;
        if(gateOpen && !won && ex*ex+ey*ey+ez*ez<2.9f) { won=true; audio.levelCleared(); if(bestTime<0 || elapsed<bestTime) bestTime=elapsed; }
        Gdx.gl.glClearColor(.002f,.005f,.02f,1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT); drawStars();
        models.begin(camera); for(ModelInstance m:world) models.render(m,environment);
        for(Crystal c:crystals) if(!c.collected) {
            c.instance.transform.setToTranslation(c.position.x, 1.25f + MathUtils.sin(pulse*2+c.position.x)*.15f,c.position.z).rotate(Vector3.Y,pulse*75); models.render(c.instance,environment);
        }
        if(!gateOpen) for(int i=-4;i<=4;i++) models.render(new ModelInstance(gateBar, exit.x+i*.22f,1.55f,exit.z-CELL*.52f),environment);
        models.end(); if(!overhead) drawHud();
        if(captureDir!=null) runCapture();
    }
    private void saveScreenshot(FileHandle file) {
        int bw=Gdx.graphics.getBackBufferWidth(), bh=Gdx.graphics.getBackBufferHeight();
        Pixmap shot=new Pixmap(bw,bh,Pixmap.Format.RGBA8888);
        byte[] pixels=ScreenUtils.getFrameBufferPixels(0,0,bw,bh,true);
        for(int i=3;i<pixels.length;i+=4) pixels[i]=(byte)255; // force opaque
        shot.getPixels().clear(); shot.getPixels().put(pixels).position(0);
        PixmapIO.writePNG(file,shot); shot.dispose();
        Gdx.app.log("Lumen","Saved "+file.path());
    }
    /** Scripted views used for README / presentation screenshots. Each view settles for 45 frames. */
    private void runCapture() {
        if(++captureFrames<45) return;
        captureFrames=0;
        String[] names={"01-welcome","02-first-crystal","03-crystal-corridor","04-locked-gate","05-overhead","06-gate-open","07-cleared"};
        if(captureStep>=0) saveScreenshot(Gdx.files.absolute(captureDir).child(names[captureStep]+".png"));
        captureStep++;
        if(captureStep>=names.length) { Gdx.app.exit(); return; }
        reset(); showHelp=false; overhead=false;
        switch(captureStep) {
            case 0: showHelp=true; break;
            case 1: placeCamera(1,1,270,-4); break;
            case 2: placeCamera(8,11,270,-3); break;
            case 3: placeCamera(13,9,180,-6); break;
            case 4: overhead=true; camera.position.set(0,58,2); break;
            case 5: for(Crystal c:crystals) c.collected=true; found=crystals.size; gateOpen=true; placeCamera(13,9,180,-6); break;
            case 6: for(Crystal c:crystals) c.collected=true; found=crystals.size; gateOpen=true; won=true; elapsed=98.4f; bestTime=elapsed; placeCamera(13,11,180,0); break;
        }
        updateCamera();
    }
    private void placeCamera(int x,int z,float yawDeg,float pitchDeg) { camera.position.set(wx(x),EYE,wz(z)); yaw=yawDeg; pitch=pitchDeg; }
    private void drawStars() {
        float w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight();
        uiShapes.setProjectionMatrix(screenProjection.setToOrtho2D(0,0,w,h)); uiShapes.begin(ShapeRenderer.ShapeType.Filled);
        for (float[] star:stars) { float shimmer=.55f+.45f*MathUtils.sin(pulse*1.7f+star[0]*30); uiShapes.setColor(.38f,.74f,1f,shimmer); uiShapes.circle(star[0]*w,star[1]*h,star[2]); }
        uiShapes.end();
    }
    private void drawHud() {
        float w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight();
        uiShapes.setProjectionMatrix(screenProjection.setToOrtho2D(0,0,w,h));
        uiShapes.begin(ShapeRenderer.ShapeType.Filled);
        uiShapes.setColor(.015f,.035f,.09f,.91f); uiShapes.rect(22,h-174,310,152); uiShapes.setColor(.08f,.82f,1f,.9f); uiShapes.rect(22,h-27,310,3);
        uiShapes.setColor(.02f,.09f,.18f,1); uiShapes.rect(42,h-132,260,8); uiShapes.setColor(.08f,.86f,1f,1); uiShapes.rect(42,h-132,260f*found/crystals.size,8);
        uiShapes.setColor(.015f,.025f,.065f,.88f); uiShapes.rect(22,20,Math.min(w-44,620),42); uiShapes.setColor(.04f,.12f,.25f,.9f); uiShapes.rect(w/2f-18,h/2f-2,36,4); uiShapes.rect(w/2f-2,h/2f-18,4,36);
        if(showHelp && !won) { uiShapes.setColor(.01f,.025f,.07f,.94f); uiShapes.rect(w/2f-265,h/2f-140,530,210); uiShapes.setColor(.08f,.82f,1f,.95f); uiShapes.rect(w/2f-265,h/2f+66,530,4); }
        if(banner>0) { uiShapes.setColor(.01f,.05f,.12f,.85f); uiShapes.rect(w/2f-190,h/2f+70,380,54); }
        if(won) {
            uiShapes.setColor(.01f,.02f,.07f,.94f); uiShapes.rect(w/2f-300,h/2f-135,600,270);
            uiShapes.setColor(1f,.72f,.18f,.95f); uiShapes.rect(w/2f-300,h/2f+131,600,4);
            // Three rating gems: gold if earned, dim if not.
            int stars=RunRating.stars(elapsed);
            for(int i=0;i<3;i++) { if(i<stars) uiShapes.setColor(1f,.74f,.2f,1); else uiShapes.setColor(.15f,.18f,.3f,1); float cx=w/2f-60+i*60, cy=h/2f-40; uiShapes.triangle(cx-16,cy,cx,cy+20,cx+16,cy); uiShapes.triangle(cx-16,cy,cx,cy-20,cx+16,cy); }
        }
        uiShapes.end(); hud.setProjectionMatrix(screenProjection); hud.begin();
        font.setColor(.25f,.9f,1f,1); font.draw(hud,"LUMEN // LABYRINTH",42,h-49); font.setColor(new Color(.6f,.72f,.9f,1)); font.draw(hud,"SECTOR 11  |  DEEP-SKY FACILITY",42,h-76);
        font.setColor(Color.WHITE); font.draw(hud,"LUMEN CRYSTALS",42,h-111); font.setColor(.22f,.9f,1f,1); font.draw(hud,found+" / "+crystals.size,244,h-111);
        font.setColor(Color.WHITE); font.draw(hud,"MISSION TIME   "+RunRating.clock(elapsed)+"   PAR "+RunRating.clock(RunRating.THREE_STAR_SECONDS),42,h-154);
        font.setColor(gateOpen?new Color(1f,.78f,.18f,1):new Color(.9f,.35f,1f,1)); font.draw(hud,gateOpen?"GATE OPEN - FOLLOW THE GOLD BEACON":"PRIMARY OBJECTIVE  COLLECT ALL 5 CRYSTALS",42,47); font.setColor(Color.WHITE);
        if(banner>0) { font.setColor(new Color(1f,.85f,.3f,1)); font.draw(hud,"CRYSTAL COLLECTED!",w/2f-88,h/2f+96); }
        if(showHelp && !won) { titleFont.setColor(new Color(.28f,.91f,1f,1)); titleFont.draw(hud,"WELCOME, EXPLORER",w/2f-211,h/2f+30); font.setColor(Color.WHITE); font.draw(hud,"CLICK THE GAME WINDOW TO CAPTURE YOUR MOUSE",w/2f-214,h/2f-2); guideFont.setColor(new Color(.64f,.77f,.95f,1)); guideFont.draw(hud,"W / A / S / D or ARROW KEYS: MOVE     MOUSE: LOOK",w/2f-230,h/2f-38); guideFont.draw(hud,"SHIFT: SPRINT   R: RESTART   M: MUTE   ESC: RELEASE MOUSE",w/2f-236,h/2f-74); guideFont.setColor(new Color(.2f,.9f,1f,1)); guideFont.draw(hud,"Press H to close this guide",w/2f-88,h/2f-110); }
        if(won) {
            int stars=RunRating.stars(elapsed);
            titleFont.setColor(new Color(1f,.72f,.18f,1)); titleFont.draw(hud,"LABYRINTH CLEARED",w/2f-190,h/2f+105);
            font.setColor(Color.WHITE); font.draw(hud,"TIME "+RunRating.clock(elapsed)+"     SCORE "+RunRating.score(elapsed)+"     BEST "+RunRating.clock(bestTime),w/2f-190,h/2f+55);
            font.setColor(new Color(1f,.8f,.3f,1)); font.draw(hud,"RANK: "+RunRating.title(stars),w/2f-60,h/2f+20);
            font.setColor(new Color(.64f,.77f,.95f,1)); font.draw(hud,"THE LUMEN NETWORK IS ONLINE.  PRESS R TO RUN AGAIN.",w/2f-215,h/2f-90);
        }
        if(audio.isMuted()) { font.setColor(new Color(.6f,.72f,.9f,1)); font.draw(hud,"SOUND OFF (M)",w-150,h-30); }
        hud.end();
    }
    /** Called by the desktop launcher when the window loses focus so no key stays "held". */
    public void releaseInput() { heldKeys.clear(); Gdx.input.setCursorCatched(false); }
    @Override public void pause() { heldKeys.clear(); }
    @Override public void resize(int w,int h){camera.viewportWidth=w;camera.viewportHeight=h;camera.update();}
    @Override public void dispose(){audio.dispose();models.dispose();hud.dispose();uiShapes.dispose();font.dispose();titleFont.dispose();guideFont.dispose();for(Model m:ownedModels)m.dispose();}
    private final class Crystal { final Vector3 position; final ModelInstance instance; boolean collected; Crystal(float x,float z,Color color){position=new Vector3(x,0,z); instance=new ModelInstance(crystalModel); instance.materials.get(0).set(ColorAttribute.createDiffuse(color)); instance.materials.get(0).set(ColorAttribute.createEmissive(color));} }
}
