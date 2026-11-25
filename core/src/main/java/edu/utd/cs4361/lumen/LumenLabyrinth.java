package edu.utd.cs4361.lumen;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.environment.PointLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;

/**
 * A self-contained low-poly first-person puzzle game for CS4361.
 * Geometry, materials, lighting, transforms, camera input and collision are all procedural.
 */
public final class LumenLabyrinth extends ApplicationAdapter {
    private static final float CELL = 4f, EYE = 1.65f, PLAYER_RADIUS = .42f;
    private static final String[] MAP = {
        "###############",
        "#S....#.......#",
        "#.###.#.#####.#",
        "#...#.#...#...#",
        "###.#.###.#.###",
        "#...#.....#...#",
        "#.#####.#####.#",
        "#.....#.....#.#",
        "#.###.#####.#.#",
        "#.#...#.....#.#",
        "#.###.#.#####.#",
        "#.....#.......#",
        "#############E#"
    };

    private PerspectiveCamera camera;
    private ModelBatch models;
    private SpriteBatch hud;
    private BitmapFont font, titleFont;
    private Environment environment;
    private final Array<Model> ownedModels = new Array<>();
    private final Array<ModelInstance> world = new Array<>();
    private final Array<Crystal> crystals = new Array<>();
    private Model wall, floor, crystalModel, gateBar, beaconModel;
    private final Vector3 spawn = new Vector3(), exit = new Vector3();
    private float yaw = 0, pitch = -5, elapsed, pulse;
    private int found;
    private boolean gateOpen, won, showHelp = true;

    @Override public void create() {
        models = new ModelBatch(); hud = new SpriteBatch();
        font = new BitmapFont(); titleFont = new BitmapFont(); titleFont.getData().setScale(2.25f);
        camera = new PerspectiveCamera(72, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, .12f, .13f, .2f, 1));
        environment.add(new DirectionalLight().set(.22f, .27f, .42f, -1f, -1f, -.35f));
        buildAssets(); buildMaze(); reset();
        Gdx.input.setCursorCatched(true);
    }

    private Material material(Color diffuse, Color emissive) {
        Material result = new Material(ColorAttribute.createDiffuse(diffuse));
        if (emissive != null) result.set(ColorAttribute.createEmissive(emissive));
        return result;
    }
    private void buildAssets() {
        ModelBuilder b = new ModelBuilder();
        wall = b.createBox(CELL, 3.6f, CELL, material(new Color(.08f,.11f,.2f,1), null), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(wall);
        floor = b.createBox(CELL, .16f, CELL, material(new Color(.035f,.045f,.09f,1), null), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(floor);
        crystalModel = b.createCone(.72f, 2.05f, .72f, 6, material(new Color(.06f,.8f,1f,1), new Color(.02f,.65f,1f,1)), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(crystalModel);
        gateBar = b.createBox(.2f, 3.0f, .2f, material(new Color(.34f,.05f,.44f,1), new Color(.3f,.01f,.45f,1)), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(gateBar);
        beaconModel = b.createCylinder(1.15f, 3.4f, 1.15f, 8, material(new Color(1f,.68f,.12f,1), new Color(1f,.42f,.03f,1)), VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal); ownedModels.add(beaconModel);
    }
    private float wx(int x) { return (x - MAP[0].length() / 2f) * CELL + CELL / 2f; }
    private float wz(int z) { return (z - MAP.length / 2f) * CELL + CELL / 2f; }
    private void add(Model model, float x, float y, float z) { world.add(new ModelInstance(model, x, y, z)); }
    private void buildMaze() {
        for (int z=0; z<MAP.length; z++) for (int x=0; x<MAP[z].length(); x++) {
            char tile = MAP[z].charAt(x); float px=wx(x), pz=wz(z);
            add(floor, px, -.1f, pz);
            if (tile == '#') add(wall, px, 1.7f, pz);
            if (tile == 'S') spawn.set(px,EYE,pz);
            if (tile == 'E') { exit.set(px,0,pz); add(beaconModel, px,1.7f,pz); environment.add(new PointLight().set(new Color(1f,.35f,.06f,1),px,2.5f,pz,16f)); }
        }
        // Five deliberately positioned landmarks create a readable route through the maze.
        addCrystal(3,1, new Color(.05f,.95f,1f,1)); addCrystal(9,3,new Color(.2f,.5f,1f,1));
        addCrystal(7,5,new Color(.2f,1f,.67f,1)); addCrystal(3,9,new Color(.82f,.25f,1f,1)); addCrystal(11,11,new Color(1f,.25f,.73f,1));
    }
    private void addCrystal(int x, int z, Color color) {
        Crystal c = new Crystal(wx(x), wz(z), color); crystals.add(c); environment.add(new PointLight().set(color, c.position.x, 1.8f, c.position.z, 7f));
    }
    private void reset() {
        camera.position.set(spawn); yaw=0; pitch=-5; elapsed=0; found=0; gateOpen=false; won=false; showHelp=true;
        for (Crystal c: crystals) c.collected=false;
        updateCamera();
    }
    private void updateCamera() {
        Vector3 direction = new Vector3(0,0,-1).rotate(Vector3.Y, yaw);
        direction.y = MathUtils.sinDeg(pitch); direction.nor(); camera.direction.set(direction); camera.up.set(Vector3.Y); camera.update();
    }
    private boolean solid(float x, float z) {
        int gx = MathUtils.floor((x - CELL/2f) / CELL + MAP[0].length()/2f);
        int gz = MathUtils.floor((z - CELL/2f) / CELL + MAP.length/2f);
        if (gz<0 || gz>=MAP.length || gx<0 || gx>=MAP[0].length()) return true;
        return MAP[gz].charAt(gx) == '#';
    }
    private void move(float dx, float dz) {
        float nx=camera.position.x+dx, nz=camera.position.z+dz;
        if (!solid(nx + Math.signum(dx)*PLAYER_RADIUS, camera.position.z) && !solid(nx + Math.signum(dx)*PLAYER_RADIUS, camera.position.z+PLAYER_RADIUS) && !solid(nx + Math.signum(dx)*PLAYER_RADIUS, camera.position.z-PLAYER_RADIUS)) camera.position.x=nx;
        boolean crossingLockedGate = !gateOpen && camera.position.z < exit.z-CELL*.52f && nz+PLAYER_RADIUS >= exit.z-CELL*.52f && Math.abs(camera.position.x-exit.x) < CELL*.5f;
        if (!crossingLockedGate && !solid(camera.position.x, nz + Math.signum(dz)*PLAYER_RADIUS) && !solid(camera.position.x+PLAYER_RADIUS, nz + Math.signum(dz)*PLAYER_RADIUS) && !solid(camera.position.x-PLAYER_RADIUS, nz + Math.signum(dz)*PLAYER_RADIUS)) camera.position.z=nz;
    }
    private void input(float dt) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.H)) showHelp=!showHelp;
        if (Gdx.input.isKeyJustPressed(Input.Keys.R)) reset();
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.input.setCursorCatched(!Gdx.input.isCursorCatched());
        if (!Gdx.input.isCursorCatched() || won) return;
        yaw -= Gdx.input.getDeltaX()*.16f; pitch = MathUtils.clamp(pitch-Gdx.input.getDeltaY()*.12f,-72,72);
        Vector3 forward = new Vector3(0,0,-1).rotate(Vector3.Y,yaw), right = new Vector3(1,0,0).rotate(Vector3.Y,yaw);
        float speed=(Gdx.input.isKeyPressed(Input.Keys.SHIFT_LEFT)?7.5f:4.5f)*dt;
        float dx=0,dz=0;
        if(Gdx.input.isKeyPressed(Input.Keys.W)) {dx+=forward.x*speed;dz+=forward.z*speed;}
        if(Gdx.input.isKeyPressed(Input.Keys.S)) {dx-=forward.x*speed;dz-=forward.z*speed;}
        if(Gdx.input.isKeyPressed(Input.Keys.A)) {dx-=right.x*speed;dz-=right.z*speed;}
        if(Gdx.input.isKeyPressed(Input.Keys.D)) {dx+=right.x*speed;dz+=right.z*speed;}
        move(dx,dz); updateCamera();
    }
    @Override public void render() {
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.08f); input(dt); if(!won) elapsed+=dt; pulse+=dt;
        for(Crystal c:crystals) if(!c.collected && camera.position.dst2(c.position)<2.25f) { c.collected=true; found++; }
        if(found==crystals.size) gateOpen=true;
        if(gateOpen && camera.position.dst2(exit)<4.2f) won=true;
        Gdx.gl.glClearColor(.005f,.008f,.025f,1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        models.begin(camera); for(ModelInstance m:world) models.render(m,environment);
        for(Crystal c:crystals) if(!c.collected) { c.instance.transform.setToTranslation(c.position.x, 1.2f + MathUtils.sin(pulse*2+c.position.x)*.15f,c.position.z).rotate(Vector3.Y,pulse*75); models.render(c.instance,environment); }
        if(!gateOpen) for(int i=-4;i<=4;i++) { ModelInstance bar=new ModelInstance(gateBar, exit.x+i*.22f,1.55f,exit.z-CELL*.52f); models.render(bar,environment); }
        models.end(); drawHud();
    }
    private void drawHud() {
        float w=Gdx.graphics.getWidth(),h=Gdx.graphics.getHeight(); hud.begin();
        font.setColor(.68f,.92f,1f,1); font.draw(hud,"LUMEN LABYRINTH",26,h-28); font.setColor(Color.WHITE);
        font.draw(hud,"CRYSTALS  "+found+" / "+crystals.size,26,h-58); font.draw(hud,String.format("TIME  %02d:%02d",(int)elapsed/60,(int)elapsed%60),26,h-82);
        font.setColor(gateOpen?new Color(1f,.8f,.25f,1):new Color(.9f,.4f,1f,1)); font.draw(hud,gateOpen?"FINAL GATE UNLOCKED - FOLLOW THE GOLD BEACON":"OBJECTIVE  FIND ALL LUMEN CRYSTALS",26,34); font.setColor(Color.WHITE);
        font.draw(hud,"+",w/2f-3,h/2f+4);
        if(showHelp && !won) { font.setColor(1,1,1,.84f); font.draw(hud,"WASD move   mouse look   SHIFT sprint   R restart   H hide help",w-445,34); font.setColor(Color.WHITE); }
        if(won) { titleFont.setColor(new Color(1f,.72f,.18f,1)); titleFont.draw(hud,"LABYRINTH CLEARED",w/2f-185,h/2f+45); font.setColor(Color.WHITE); font.draw(hud,"You restored the Lumen network in "+String.format("%02d:%02d",(int)elapsed/60,(int)elapsed%60)+". Press R to run it again.",w/2f-230,h/2f+8); }
        hud.end();
    }
    @Override public void resize(int w,int h){camera.viewportWidth=w;camera.viewportHeight=h;camera.update();}
    @Override public void dispose(){models.dispose();hud.dispose();font.dispose();titleFont.dispose();for(Model m:ownedModels)m.dispose();}
    private final class Crystal { final Vector3 position; final ModelInstance instance; boolean collected; Crystal(float x,float z,Color color){position=new Vector3(x,0,z); instance=new ModelInstance(crystalModel); instance.materials.get(0).set(ColorAttribute.createDiffuse(color)); instance.materials.get(0).set(ColorAttribute.createEmissive(color));} }
}
