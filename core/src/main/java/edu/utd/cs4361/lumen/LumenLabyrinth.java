package edu.utd.cs4361.lumen;

import com.badlogic.gdx.ApplicationAdapter;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.ColorAttribute;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.math.MathUtils;

/** First-person test scene for Lumen Labyrinth: the maze rendered from MazeLayout. */
public final class LumenLabyrinth extends ApplicationAdapter {
    private static final float CELL = MazeLayout.CELL, EYE = 1.65f, PLAYER_RADIUS = .42f;
    private static final String[] MAP = MazeLayout.MAP;
    private PerspectiveCamera camera;
    private ModelBatch models;
    private Environment environment;
    private final Array<Model> ownedModels = new Array<>();
    private final Array<ModelInstance> world = new Array<>();
    private Model wall, floor;
    private final Vector3 spawn = new Vector3();
    private final Vector3 tmpForward = new Vector3(), tmpRight = new Vector3();
    private final Vector3 tmpDir = new Vector3();
    private float yaw = 180, pitch = 0;
    @Override public void create() {
        models = new ModelBatch();
        camera = new PerspectiveCamera(72, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        environment = new Environment();
        environment.set(new ColorAttribute(ColorAttribute.AmbientLight, .35f,.38f,.5f,1));
        environment.add(new DirectionalLight().set(.48f, .55f, .82f, -1f, -1f, -.35f));
        buildAssets(); buildMaze();
        camera.position.set(spawn);
        updateCamera();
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
        }
    }
    private void updateCamera() {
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
        if (!solid(camera.position.x, nz + Math.signum(dz)*PLAYER_RADIUS)) camera.position.z=nz;
    }
    private void input(float dt) {
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) Gdx.input.setCursorCatched(!Gdx.input.isCursorCatched());
        if (!Gdx.input.isCursorCatched() && Gdx.input.justTouched()) Gdx.input.setCursorCatched(true);
        if (Gdx.input.isCursorCatched()) {
            yaw -= Gdx.input.getDeltaX()*.16f;
            pitch = MathUtils.clamp(pitch-Gdx.input.getDeltaY()*.12f,-72,72);
            Vector3 forward = tmpForward.set(0,0,-1).rotate(Vector3.Y,yaw), right = tmpRight.set(1,0,0).rotate(Vector3.Y,yaw);
            boolean sprint = down(Input.Keys.SHIFT_LEFT, Input.Keys.SHIFT_RIGHT);
            float speed=(sprint?7.5f:4.5f)*dt;
            float dx=0,dz=0;
            if(down(Input.Keys.W,Input.Keys.UP)) {dx+=forward.x*speed;dz+=forward.z*speed;}
            if(down(Input.Keys.S,Input.Keys.DOWN)) {dx-=forward.x*speed;dz-=forward.z*speed;}
            if(down(Input.Keys.A,Input.Keys.LEFT)) {dx-=right.x*speed;dz-=right.z*speed;}
            if(down(Input.Keys.D,Input.Keys.RIGHT)) {dx+=right.x*speed;dz+=right.z*speed;}
            if(dx!=0||dz!=0) move(dx,dz);
        }
        updateCamera();
    }
    private boolean down(int first, int second) { return Gdx.input.isKeyPressed(first) || Gdx.input.isKeyPressed(second); }
    @Override public void render() {
        float dt=Math.min(Gdx.graphics.getDeltaTime(),.08f); input(dt);
        Gdx.gl.glClearColor(.002f,.005f,.02f,1); Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT|GL20.GL_DEPTH_BUFFER_BIT);
        models.begin(camera); for(ModelInstance m:world) models.render(m,environment);
        models.end();
    }
    @Override public void resize(int w,int h){camera.viewportWidth=w;camera.viewportHeight=h;camera.update();}
    @Override public void dispose(){models.dispose();for(Model m:ownedModels)m.dispose();}
}
